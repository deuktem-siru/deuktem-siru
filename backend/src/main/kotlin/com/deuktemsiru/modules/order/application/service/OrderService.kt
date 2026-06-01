package com.deuktemsiru.modules.order.application.service

import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import com.deuktemsiru.common.orNotFound
import com.deuktemsiru.common.safePage
import com.deuktemsiru.common.toEnumOrThrow
import com.deuktemsiru.common.toLocalDateOrThrow
import com.deuktemsiru.common.toLocalTimeOrThrow
import com.deuktemsiru.common.today
import com.deuktemsiru.core.CommerceCore
import com.deuktemsiru.modules.catalog.api.Inventory
import com.deuktemsiru.modules.identity.api.MemberRole
import com.deuktemsiru.modules.identity.api.Members
import com.deuktemsiru.modules.order.api.OrderStatus
import com.deuktemsiru.modules.order.application.dto.CreateOrderRequest
import com.deuktemsiru.modules.order.application.dto.CreateOrderResponse
import com.deuktemsiru.modules.order.application.dto.OrderDetailResponse
import com.deuktemsiru.modules.order.application.dto.OrderItemRequest
import com.deuktemsiru.modules.order.application.dto.OrderListItemResponse
import com.deuktemsiru.modules.order.application.dto.SalesResponse
import com.deuktemsiru.modules.order.application.dto.TopProduct
import com.deuktemsiru.modules.order.application.dto.UpdateOrderStatusRequest
import com.deuktemsiru.modules.order.adapter.out.persistence.OrderRepository
import com.deuktemsiru.modules.order.domain.OrderItem
import com.deuktemsiru.modules.order.domain.Orders
import com.deuktemsiru.modules.order.application.service.PaymentService
import com.deuktemsiru.modules.store.api.Stores
import java.security.SecureRandom
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class OrderService(
    private val orderRepository: OrderRepository,
    private val payments: PaymentService,
    private val inventory: Inventory,
    private val memberService: Members,
    private val storeOwnershipService: Stores,
    private val clock: Clock,
) {
    private companion object {
        private const val PICKUP_CODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        private val secureRandom = SecureRandom()
    }

    @Transactional
    fun createOrder(consumerId: Long, req: CreateOrderRequest): CreateOrderResponse {
        val consumer = memberService.findMemberForUpdate(consumerId)
        require(consumer.role == MemberRole.CONSUMER) { "소비자 계정만 주문할 수 있습니다." }
        require(req.items.isNotEmpty()) { "주문 항목이 없습니다." }
        val orderItems = req.items
            .groupBy { it.productId }
            .map { (productId, items) ->
                val quantity = items.sumOf { item ->
                    require(item.quantity > 0) { "주문 수량은 1개 이상이어야 합니다." }
                    item.quantity
                }
                OrderItemRequest(productId = productId, quantity = quantity)
            }

        val pickupTime = req.pickupTime?.toLocalTimeOrThrow("픽업 시간")
        req.requestId?.let { id ->
            val previous = orderRepository.findByConsumerAndRequestId(consumer, id)
            if (previous != null) {
                val payment = checkNotNull(payments.latest(previous))
                require(previous.pickupTime == pickupTime && payment.method.name == (req.paymentMethod ?: "CASH").uppercase() &&
                    previous.items.associate { it.product.productId to it.quantity } == orderItems.associate { it.productId to it.quantity }
                ) { "다른 주문에 사용된 요청 ID입니다." }
                return CreateOrderResponse.from(previous, payment)
            }
        }
        val lockedProducts = inventory.lockProducts(orderItems.map { it.productId })

        // 첫 번째 상품에서 가게 결정
        val firstProduct = lockedProducts.getValue(orderItems.first().productId).product
        val store = firstProduct.store
        requirePickupTimeWithinWindows(
            pickupTime,
            orderItems.map { item ->
                lockedProducts.getValue(item.productId).product.let { it.pickupStart to it.pickupEnd }
            },
        )

        val order = Orders(
            consumer = consumer,
            store = store,
            requestId = req.requestId,
            pickupCode = generatePickupCode(),
            pickupTime = pickupTime,
        )

        order.items += orderItems.map { itemReq ->
            val stock = lockedProducts.getValue(itemReq.productId)
            val product = stock.product
            require(product.store.storeId == store.storeId) { "같은 가게의 상품만 주문할 수 있습니다." }
            stock.reserve(today(), itemReq.quantity)

            OrderItem(
                order = order,
                product = product,
                quantity = itemReq.quantity,
                unitPrice = product.discountPrice,
            )
        }
        order.totalPrice = order.items.sumOf { it.unitPrice * it.quantity }

        val saved = orderRepository.save(order)
        val payment = payments.charge(saved, req.paymentMethod)
        return CreateOrderResponse.from(saved, payment)
    }

    fun getMyOrders(
        consumerId: Long,
        statusFilter: String? = null,
        page: Int = 0,
        size: Int = 20,
    ): List<OrderListItemResponse> {
        val consumer = memberService.findMember(consumerId)
        val pageable = safePage(page, size)
        val orders = if (statusFilter != null) {
            val target = statusFilter.toEnumOrThrow<OrderStatus>("주문 상태")
            orderRepository.findByConsumerAndStatusOrderByCreatedAtDesc(consumer, target, pageable)
        } else {
            orderRepository.findByConsumerOrderByCreatedAtDesc(consumer, pageable)
        }
        return orders.map { OrderListItemResponse.from(it) }
    }

    fun getOrder(consumerId: Long, orderId: Long): OrderDetailResponse {
        val order = findConsumerOrder(consumerId, orderId)
        return OrderDetailResponse.from(order, payments.latest(order))
    }

    @Transactional
    fun cancelOrder(consumerId: Long, orderId: Long): OrderDetailResponse {
        val order = findConsumerOrder(consumerId, orderId, forUpdate = true)
        require(
            CommerceCore.canTransition(order.status.name, OrderStatus.CANCELLED.name)
        ) { "픽업 완료되거나 이미 취소된 주문은 취소할 수 없습니다." }

        cancelAndRefund(order)
        return OrderDetailResponse.from(order, payments.latest(order))
    }

    // ── 판매자용 ──────────────────────────────────────────────────────────────

    fun getStoreOrders(
        sellerId: Long,
        status: String? = null,
        date: String? = null,
        page: Int = 0,
        size: Int = 20,
    ): List<OrderDetailResponse> {
        val store = storeOwnershipService.findSellerStoreOrNull(sellerId) ?: return emptyList()
        val targetStatus = status?.toEnumOrThrow<OrderStatus>("주문 상태")
        val pageable = safePage(page, size)
        val targetDate = date?.toLocalDateOrThrow()
        val orderedPageable = PageRequest.of(pageable.pageNumber, pageable.pageSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        val orders = orderRepository.findByCriteria(
            store, targetStatus, targetDate?.atStartOfDay(), targetDate?.plusDays(1)?.atStartOfDay(),
            orderedPageable,
        )

        val latest = payments.latestByOrder(orders.map { it.orderId })
        return orders.map { OrderDetailResponse.from(it, latest[it.orderId]) }
    }

    fun getStoreOrder(sellerId: Long, orderId: Long): OrderDetailResponse {
        val order = findSellerOrder(sellerId, orderId)
        return OrderDetailResponse.from(order, payments.latest(order))
    }

    @Transactional
    fun updateOrderStatus(sellerId: Long, orderId: Long, req: UpdateOrderStatusRequest): OrderDetailResponse {
        val order = findSellerOrder(sellerId, orderId, forUpdate = true)
        val previousStatus = order.status
        require(CommerceCore.canTransition(previousStatus.name, req.status.name, allowRepeat = true)) {
            "주문 상태를 ${order.status}에서 ${req.status}(으)로 변경할 수 없습니다."
        }
        if (req.status == OrderStatus.CANCELLED) {
            cancelAndRefund(order)
        } else {
            order.status = req.status
        }
        if (previousStatus != OrderStatus.PICKED_UP && req.status == OrderStatus.PICKED_UP) {
            applyPickupStats(order)
        }
        return OrderDetailResponse.from(order, payments.latest(order))
    }

    @Transactional
    fun verifyPickupCode(sellerId: Long, pickupCode: String): OrderDetailResponse {
        val order = findConfirmablePickupOrder(sellerId, pickupCode)
        return OrderDetailResponse.from(order, payments.latest(order))
    }

    @Transactional
    fun confirmPickupCode(sellerId: Long, orderId: Long, pickupCode: String): OrderDetailResponse {
        val order = findConfirmablePickupOrder(sellerId, pickupCode)
        require(order.orderId == orderId) { "주문과 픽업 코드가 일치하지 않습니다." }
        order.status = OrderStatus.PICKED_UP
        applyPickupStats(order)
        return OrderDetailResponse.from(order, payments.latest(order))
    }

    fun getSalesStats(sellerId: Long, period: String = "DAY", targetDate: LocalDate = today()): SalesResponse {
        val salesPeriod = SalesPeriod.from(period)
        val (start, endExclusive) = salesPeriod.window(targetDate)
        val store = storeOwnershipService.findSellerStoreOrNull(sellerId)
        val periodOrders = store?.let {
            orderRepository.findByCriteria(
                it, OrderStatus.PICKED_UP, start.atStartOfDay(), endExclusive.atStartOfDay(),
            )
        }.orEmpty()
        val buyers = periodOrders.groupingBy { it.consumer.memberId }.eachCount()
        val hourly = MutableList(24) { 0L }
        for (order in periodOrders) hourly[order.createdAt.hour] += order.items.sumOf { it.quantity.toLong() }
        return SalesResponse(
            buyerCount = buyers.size,
            repeatBuyerCount = buyers.values.count { it >= 2 },
            hourlyUnits = hourly,
            totalAmount = periodOrders.sumOf { it.totalPrice },
            totalOrders = periodOrders.size,
            listedQuantity = store?.let { inventory.listedQuantity(it, start, endExclusive) } ?: 0L,
            pickedUpQuantity = hourly.sum(),
            chartData = salesPeriod.chartData(targetDate, periodOrders),
            topProducts = topProductCounts(periodOrders).map { (name, count) ->
                TopProduct(productName = name, soldCount = count)
            },
            carbonSavedKg = 0.0,
        )
    }

    // ── 내부 유틸 ────────────────────────────────────────────────────────────

    private fun findConsumerOrder(consumerId: Long, orderId: Long, forUpdate: Boolean = false): Orders =
        findOrder(orderId, forUpdate = forUpdate) { it.consumer.memberId == consumerId }

    private fun findSellerOrder(sellerId: Long, orderId: Long, forUpdate: Boolean = false): Orders {
        val store = storeOwnershipService.findSellerStore(sellerId)
        return findOrder(orderId, forUpdate) { it.store.storeId == store.storeId }
    }

    private fun findOrder(orderId: Long, forUpdate: Boolean = false, canAccess: (Orders) -> Boolean): Orders {
        val order = if (forUpdate) orderRepository.findByIdForUpdate(orderId) else orderRepository.findById(orderId)
        return order
            .orNotFound("주문을 찾을 수 없습니다.")
            .also { require(canAccess(it)) { "접근 권한이 없습니다." } }
    }

    private fun findConfirmablePickupOrder(sellerId: Long, pickupCode: String): Orders {
        val store = storeOwnershipService.findSellerStore(sellerId)
        return (orderRepository.findByPickupCodeForUpdate(pickupCode)
            ?: throw NoSuchElementException("픽업 코드를 찾을 수 없습니다."))
            .also {
                require(it.store.storeId == store.storeId) { "접근 권한이 없습니다." }
                require(CommerceCore.canTransition(it.status.name, OrderStatus.PICKED_UP.name)) { "픽업 대기 중인 주문만 확인할 수 있습니다." }
            }
    }

    private fun today(): LocalDate = clock.today()

    private fun cancelAndRefund(order: Orders) {
        if (order.status == OrderStatus.CANCELLED) return

        order.status = OrderStatus.CANCELLED
        payments.refund(order)
        inventory.restore(order.items.map { it.product.productId to it.quantity })
    }

    private fun applyPickupStats(order: Orders) {
        val originalTotal = order.items.sumOf { it.product.originalPrice * it.quantity }
        memberService.recordPickup(
            order.consumer.memberId,
            (originalTotal - order.totalPrice).coerceAtLeast(0),
            order.items.sumOf { it.quantity },
        )
    }

    private fun topProductCounts(orders: List<Orders>): List<Pair<String, Int>> =
        orders.flatMap { it.items }
            .groupBy { it.product.productId }
            .values
            .map { items -> items.first().product.name to items.sumOf { it.quantity } }
            .sortedByDescending { it.second }
            .take(3)

    // B2: existsByPickupCode 확인과 저장 사이의 race condition 대응 —
    //     고유 제약 위반(DataIntegrityViolationException)이 발생할 경우 호출 측(createOrder)
    //     트랜잭션이 롤백되므로, 여기서는 DB 에 아직 없는 코드를 반환하는 것에 집중한다.
    //     반복 생성으로 충돌 확률을 최소화하고, 나머지는 unique constraint 에 의존한다.
    private fun generatePickupCode(): String =
        (generateSequence { randomPickupCode(6) }.take(10) + generateSequence { uuidPickupCode(8) }.take(5))
            .firstOrNull { !orderRepository.existsByPickupCode(it) }
            ?: error("픽업 코드를 생성할 수 없습니다.")

    private fun randomPickupCode(length: Int): String =
        (1..length)
            .map { PICKUP_CODE_CHARS[secureRandom.nextInt(PICKUP_CODE_CHARS.length)] }
            .joinToString("")

    private fun uuidPickupCode(length: Int): String =
        UUID.randomUUID().toString().replace("-", "").uppercase().take(length)

}

internal fun requirePickupTimeWithinWindows(
    pickupTime: LocalTime?,
    windows: List<Pair<LocalTime, LocalTime>>,
) {
    if (pickupTime == null) return
    require(windows.all { (start, end) -> CommerceCore.allowsPickup(start, end, pickupTime) }) {
        "선택한 픽업 시간이 상품의 픽업 가능 시간을 벗어났습니다."
    }
}
