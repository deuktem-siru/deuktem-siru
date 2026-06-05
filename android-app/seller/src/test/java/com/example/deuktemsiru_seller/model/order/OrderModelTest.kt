package com.example.deuktemsiru_seller.model.order

import com.example.deuktemsiru_seller.domain.order.*

import com.example.deuktemsiru_seller.domain.model.OrderApiResponse
import com.example.deuktemsiru_seller.domain.model.OrderStatus
import com.example.deuktemsiru_seller.domain.model.SettlementItem
import org.junit.Assert.*
import org.junit.Test

class OrderModelTest {
    private fun order(id: Long, status: String) = OrderApiResponse(id = id, status = status, totalAmount = 1000, items = emptyList())

    @Test fun `order item names omit promotional prefixes`() {
        fun item(name: String) = com.example.deuktemsiru_seller.domain.model.OrderItemApiResponse(
            name = name, quantity = 1, price = 1000,
        )
        assertEquals("반찬 3종", item("오늘 마감할인 오늘의 반찬 3종").displayName)
        assertEquals("소금빵", item("오늘 마감할인 소금빵").displayName)
        assertEquals("소금빵", item("소금빵").displayName)
    }

    @Test fun `order actions exclude repeats and unknown states`() {
        assertTrue(OrderStatus.Pending.canMoveTo(OrderStatus.Confirmed))
        assertTrue(OrderStatus.Confirmed.canMoveTo(OrderStatus.Cancelled))
        assertFalse(OrderStatus.Pending.canMoveTo(OrderStatus.PickedUp))
        assertFalse(OrderStatus.PickedUp.canMoveTo(OrderStatus.PickedUp))
        assertFalse(OrderStatus.Unknown.canMoveTo(OrderStatus.Confirmed))
    }

    @Test fun `only live settlements compare the monthly fee estimate`() {
        val item = SettlementItem(0, "2026-03-01", "2026-03-31", 1050, 32, 1018, "PENDING", null)
        assertFalse(item.estimateDiffers())
        assertTrue(item.copy(platformFee = 31, settlementAmount = 1019).estimateDiffers())
        assertFalse(item.copy(settlementId = 1, platformFee = 31, settlementAmount = 1019).estimateDiffers())
    }

    @Test fun `tabs and new order detection follow status transitions`() {
        val model = OrderModel()
        val pending = order(1, "PENDING")
        model.orders = listOf(pending, order(2, "CANCELLED"), order(3, "PICKED_UP"))
        assertEquals(listOf(1L), model.ordersForTab(0).map { it.id })
        assertEquals(listOf(2L, 3L), model.ordersForTab(3).map { it.id })
        assertFalse(model.hasNewPendingOrders(model.orders))
        assertTrue(model.hasNewPendingOrders(model.orders + order(4, "PENDING")))
        model.replace(pending.copy(status = "CONFIRMED"))
        assertTrue(model.ordersForTab(0).isEmpty())
        assertEquals(listOf(1L), model.ordersForTab(1).map { it.id })
        assertTrue(model.visibleOrderIdsChanged(1, emptyList()))
    }
}
