package com.deuktemsiru.modules.order.api

import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.order.domain.Orders
import com.deuktemsiru.modules.store.domain.Store
import java.time.LocalDateTime

enum class OrderStatus { PENDING, CONFIRMED, PICKED_UP, CANCELLED }
enum class PaymentMethod { SIRU, CARD, CASH }
enum class PaymentStatus { PENDING, COMPLETED, FAILED, REFUNDED }

data class PaymentView(val method: PaymentMethod, val status: PaymentStatus)

interface OrderQueries {
    fun count(): Long
    fun forReview(orderId: Long): Orders
    fun customers(store: Store): List<Member>
    fun pickedUpSales(store: Store, start: LocalDateTime, endExclusive: LocalDateTime): Long
}
