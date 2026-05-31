package com.deuktemsiru

import com.deuktemsiru.modules.catalog.adapter.out.persistence.ProductRepository
import com.deuktemsiru.modules.catalog.application.dto.SaleItemRequest
import com.deuktemsiru.modules.catalog.application.service.SellerCatalogService
import com.deuktemsiru.modules.catalog.domain.Product
import com.deuktemsiru.modules.catalog.domain.ProductStatus
import com.deuktemsiru.modules.identity.adapter.out.persistence.MemberRepository
import com.deuktemsiru.modules.identity.api.MemberRole
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.order.api.OrderStatus
import com.deuktemsiru.modules.order.application.dto.CreateOrderRequest
import com.deuktemsiru.modules.order.application.dto.OrderItemRequest
import com.deuktemsiru.modules.order.application.dto.UpdateOrderStatusRequest
import com.deuktemsiru.modules.order.application.service.OrderService
import com.deuktemsiru.modules.review.application.service.ReviewCreateRequest
import com.deuktemsiru.modules.review.application.service.ReviewService
import com.deuktemsiru.modules.store.adapter.out.persistence.StoreRepository
import com.deuktemsiru.modules.store.domain.Store
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.test.annotation.DirtiesContext
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer

/**
 * 결제·픽업·리뷰 경로 통합 테스트. (PLAN P0-2)
 * 롤백과 동시성을 실제로 확인해야 해서 @Transactional 없이 매번 커밋한다.
 * 테스트끼리 간섭하지 않도록 상품과 구매자는 테스트마다 새로 만든다.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = ["spring.flyway.enabled=true", "spring.jpa.hibernate.ddl-auto=validate"])
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class OrderPaymentIntegrationTest {

    companion object {
        @Container
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:18.7")
    }

    @Autowired
    private lateinit var orderService: OrderService

    @Autowired
    private lateinit var settlements: com.deuktemsiru.modules.settlement.application.service.SettlementService

    @Autowired
    private lateinit var reviewService: ReviewService

    @Autowired
    private lateinit var memberRepository: MemberRepository

    @Autowired
    private lateinit var storeRepository: StoreRepository

    @Autowired
    private lateinit var productRepository: ProductRepository

    @Autowired
    private lateinit var sellerService: SellerCatalogService

    @Test
    fun `할인율은 선택 값이고 전송하면 할인가와 일치해야 한다`() {
        val id = seller().memberId
        val request = SaleItemRequest(
            name = "할인 검증", originalPrice = 1001, discountPrice = 600, discountRate = 40,
            quantityTotal = 2, pickupStart = "16:00", pickupEnd = "18:00", availableDate = LocalDate.now().toString(),
        )
        assertEquals(600, sellerService.createProduct(id, request).discountPrice)
        assertThrows(IllegalArgumentException::class.java) {
            sellerService.createProduct(id, request.copy(discountPrice = 601))
        }
        val direct = request.copy(discountRate = null, discountPrice = 601)
        assertEquals(601, sellerService.createProduct(id, direct).discountPrice)
        assertThrows(IllegalArgumentException::class.java) {
            sellerService.createProduct(id, direct.copy(pickupEnd = direct.pickupStart))
        }
    }

    @Test
    fun `판매자 주문 목록은 날짜 필터 없이도 조회된다`() {
        val seller = seller()
        val product = newProduct(storeOf(seller), quantity = 2, price = 7_000)
        val consumer = newConsumer(balance = 20_000, siruLinked = true)
        val order = orderSiru(consumer, product)

        val all = orderService.getStoreOrders(seller.memberId)
        org.junit.jupiter.api.Assertions.assertTrue(all.any { it.orderId == order.orderId })
        val pending = orderService.getStoreOrders(seller.memberId, status = "PENDING")
        org.junit.jupiter.api.Assertions.assertTrue(pending.any { it.orderId == order.orderId })
        val dated = orderService.getStoreOrders(seller.memberId, date = LocalDate.now().toString())
        org.junit.jupiter.api.Assertions.assertTrue(dated.any { it.orderId == order.orderId })
    }

    @Test
    fun `주문에서 픽업 코드 검증까지 정상 흐름이 성립한다`() {
        val seller = seller()
        val store = storeOf(seller)
        val product = newProduct(store, quantity = 2, price = 7_000)
        val consumer = newConsumer(balance = 20_000, siruLinked = true)

        val request = CreateOrderRequest(
            items = listOf(OrderItemRequest(product.productId, 2)), paymentMethod = "SIRU", requestId = UUID.randomUUID(),
        )
        val order = orderService.createOrder(consumer.memberId, request)
        assertEquals(order, orderService.createOrder(consumer.memberId, request))
        assertThrows(IllegalArgumentException::class.java) {
            orderService.createOrder(consumer.memberId, request.copy(paymentMethod = "CASH"))
        }
        assertEquals(14_000, order.totalPrice)
        assertEquals(6_000, memberRepository.findById(consumer.memberId).get().siruBalance)
        assertEquals(0, productRepository.findById(product.productId).get().quantityRemaining)

        orderService.updateOrderStatus(seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.CONFIRMED))

        // 코드가 틀리면 픽업이 성립하지 않는다.
        assertThrows(NoSuchElementException::class.java) {
            orderService.confirmPickupCode(seller.memberId, order.orderId, "WRONGCODE")
        }

        val pickedUp = orderService.confirmPickupCode(seller.memberId, order.orderId, order.pickupCode!!)
        assertEquals(OrderStatus.PICKED_UP, pickedUp.status)
        assertThrows(IllegalArgumentException::class.java) {
            orderService.confirmPickupCode(seller.memberId, order.orderId, order.pickupCode)
        }
        assertThrows(IllegalArgumentException::class.java) {
            orderService.cancelOrder(consumer.memberId, order.orderId)
        }
        val repeated = orderService.updateOrderStatus(
            seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.PICKED_UP),
        )
        assertEquals(OrderStatus.PICKED_UP, repeated.status)

        val date = java.time.LocalDateTime.parse(pickedUp.createdAt)
        Executors.newFixedThreadPool(2).use { pool ->
            val requests = pool.invokeAll(List(2) {
                Callable { settlements.requestWithdrawal(seller.memberId, date.year, date.monthValue) }
            })
            assertEquals(1, requests.map { it.get().settlementId }.distinct().size)
        }
    }

    @Test
    fun `시루 잔액이 부족하면 주문이 거절되고 재고와 잔액이 그대로 남는다`() {
        val product = newProduct(storeOf(seller()), quantity = 3, price = 10_000)
        val consumer = newConsumer(balance = 9_999, siruLinked = true)

        val error = assertThrows(IllegalArgumentException::class.java) { orderSiru(consumer, product) }

        assertEquals("시루 잔액이 부족합니다.", error.message)
        assertEquals(3, productRepository.findById(product.productId).get().quantityRemaining)
        assertEquals(9_999, memberRepository.findById(consumer.memberId).get().siruBalance)
    }

    @Test
    fun `시루 미연동 계정은 시루 결제로 주문할 수 없다`() {
        val product = newProduct(storeOf(seller()), quantity = 3, price = 10_000)
        val consumer = newConsumer(balance = 50_000, siruLinked = false)

        val error = assertThrows(IllegalArgumentException::class.java) { orderSiru(consumer, product) }

        assertEquals("시루 계정 연동이 필요합니다.", error.message)
        assertEquals(3, productRepository.findById(product.productId).get().quantityRemaining)
    }

    @Test
    fun `동시 주문은 재고를 초과 판매하지 않는다`() {
        val stock = 5
        val attempts = 12
        val product = newProduct(storeOf(seller()), quantity = stock, price = 5_000)
        val consumers = (1..attempts).map { newConsumer() }

        val pool = Executors.newFixedThreadPool(attempts)
        val succeeded = try {
            pool.invokeAll(
                consumers.map { consumer ->
                    Callable {
                        runCatching {
                            orderService.createOrder(
                                consumer.memberId,
                                CreateOrderRequest(items = listOf(OrderItemRequest(product.productId, 1))),
                            )
                        }.isSuccess
                    }
                },
            ).count { it.get() }
        } finally {
            pool.shutdown()
            pool.awaitTermination(60, TimeUnit.SECONDS)
        }

        val reloaded = productRepository.findById(product.productId).get()
        assertEquals(stock, succeeded)
        assertEquals(0, reloaded.quantityRemaining)
        assertEquals(ProductStatus.SOLD_OUT, reloaded.status)
    }

    @Test
    fun `리뷰는 픽업 완료된 본인 주문에 1건만 쓸 수 있다`() {
        val seller = seller()
        val store = storeOf(seller)
        val product = newProduct(store, quantity = 2, price = 7_000)
        val consumer = newConsumer()
        val order = orderService.createOrder(
            consumer.memberId,
            CreateOrderRequest(items = listOf(OrderItemRequest(product.productId, 1))),
        )
        val review = ReviewCreateRequest(storeId = store.storeId, orderId = order.orderId, rating = 5, content = "좋았습니다")

        assertEquals(
            "픽업 완료된 주문에만 리뷰를 작성할 수 있습니다.",
            assertThrows(IllegalArgumentException::class.java) {
                reviewService.createReview(consumer.memberId, review)
            }.message,
        )

        orderService.updateOrderStatus(seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.CONFIRMED))
        orderService.updateOrderStatus(seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.PICKED_UP))

        reviewService.createReview(consumer.memberId, review)

        assertEquals(
            "이미 작성한 리뷰가 있습니다.",
            assertThrows(IllegalArgumentException::class.java) {
                reviewService.createReview(consumer.memberId, review.copy(rating = 1))
            }.message,
        )
        assertEquals(
            "본인의 주문에만 리뷰를 작성할 수 있습니다.",
            assertThrows(IllegalArgumentException::class.java) {
                reviewService.createReview(newConsumer().memberId, review)
            }.message,
        )
        assertEquals(
            "별점은 1~5 사이여야 합니다.",
            assertThrows(IllegalArgumentException::class.java) {
                reviewService.createReview(consumer.memberId, review.copy(rating = 6))
            }.message,
        )
    }

    // ── 테스트 데이터 ────────────────────────────────────────────────────────

    private fun seller(): Member = memberRepository.findByEmail("bakery@test.com").orElseThrow()

    private fun storeOf(seller: Member): Store = storeRepository.findByOwner(seller).orElseThrow()

    private fun orderSiru(consumer: Member, product: Product) = orderService.createOrder(
        consumer.memberId,
        CreateOrderRequest(items = listOf(OrderItemRequest(product.productId, 1)), paymentMethod = "SIRU"),
    )

    private fun newConsumer(balance: Int = 0, siruLinked: Boolean = false): Member {
        val unique = UUID.randomUUID().toString()
        return memberRepository.save(
            Member(
                providerId = "kakao_$unique",
                email = "$unique@test.local",
                name = "테스트구매자",
                nickname = unique.take(8),
                role = MemberRole.CONSUMER,
                isSiruLinked = siruLinked,
                siruBalance = balance,
            ),
        )
    }

    private fun newProduct(store: Store, quantity: Int, price: Int): Product =
        productRepository.save(
            Product(
                store = store,
                name = "테스트상품 ${UUID.randomUUID()}",
                originalPrice = price * 2,
                discountPrice = price,
                quantityTotal = quantity,
                quantityRemaining = quantity,
                pickupStart = LocalTime.of(0, 0),
                pickupEnd = LocalTime.of(23, 59),
                availableDate = LocalDate.now(),
            ),
        )
}
