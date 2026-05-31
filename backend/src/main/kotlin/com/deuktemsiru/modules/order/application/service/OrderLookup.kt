package com.deuktemsiru.modules.order.application.service

import com.deuktemsiru.common.orNotFound
import com.deuktemsiru.modules.catalog.api.ProductDeleting
import com.deuktemsiru.modules.order.api.OrderQueries
import com.deuktemsiru.modules.order.api.OrderStatus
import com.deuktemsiru.modules.order.adapter.out.persistence.OrderRepository
import com.deuktemsiru.modules.store.api.PendingOrders
import com.deuktemsiru.modules.store.domain.Store
import java.time.LocalDateTime
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class OrderLookup(private val orders: OrderRepository) : OrderQueries, PendingOrders {
    override fun count() = orders.count()

    override fun forReview(orderId: Long) = orders.findById(orderId).orNotFound("주문을 찾을 수 없습니다.")

    override fun customers(store: Store) = orders.findByStoreOrderByCreatedAtDesc(store).map { it.consumer }

    override fun pendingCount(store: Store) = orders.countByStoreAndStatus(store, OrderStatus.PENDING).toInt()

    override fun pickedUpSales(store: Store, start: LocalDateTime, endExclusive: LocalDateTime) =
        orders.sumTotalPriceByStoreAndStatusBetween(store, OrderStatus.PICKED_UP, start, endExclusive)

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    fun beforeProductDeletion(event: ProductDeleting) {
        val active = listOf(OrderStatus.PENDING, OrderStatus.CONFIRMED)
        require(!orders.existsActiveOrderForProduct(event.store, active, event.product)) {
            "진행 중인 주문이 있는 상품은 취소할 수 없습니다."
        }
    }
}
