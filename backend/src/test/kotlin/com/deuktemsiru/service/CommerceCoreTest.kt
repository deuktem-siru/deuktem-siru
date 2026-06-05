package com.deuktemsiru.service

import com.deuktemsiru.application.port.out.OrderRepository
import com.deuktemsiru.application.port.out.SettlementRepository
import com.deuktemsiru.application.service.SettlementService
import com.deuktemsiru.application.service.StoreOwnershipService
import com.deuktemsiru.application.service.requirePickupTimeWithinWindows
import com.deuktemsiru.core.CommerceCore
import com.deuktemsiru.domain.OrderStatus
import com.deuktemsiru.domain.Store
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class CommerceCoreTest {
    @Test
    fun sharedEndpointIsInclusiveButOneNanosecondOutsideIsRejected() {
        val at = LocalTime.NOON
        val windows = listOf(at.minusHours(1) to at, at to at.plusHours(1))
        requirePickupTimeWithinWindows(at, windows)
        requirePickupTimeWithinWindows(null, windows)
        assertThrows(IllegalArgumentException::class.java) {
            requirePickupTimeWithinWindows(at.minusNanos(1), windows)
        }
        assertThrows(IllegalArgumentException::class.java) {
            requirePickupTimeWithinWindows(at.plusNanos(1), windows)
        }
    }

    @Test
    fun transitionsUseWireNamesAndOnlySellerUpdatesCanRepeat() {
        assertTrue(CommerceCore.canTransition("PENDING", "CONFIRMED"))
        assertTrue(CommerceCore.canTransition("CONFIRMED", "PICKED_UP"))
        assertFalse(CommerceCore.canTransition("PENDING", "PICKED_UP"))
        assertFalse(CommerceCore.canTransition("CANCELLED", "CANCELLED"))
        assertTrue(CommerceCore.canTransition("CANCELLED", "CANCELLED", allowRepeat = true))
        assertFalse(CommerceCore.canTransition("UNKNOWN", "UNKNOWN", allowRepeat = true))
    }

    @Test
    fun currentSettlementRoundsMonthlySalesOnce() {
        val orders = mock(OrderRepository::class.java)
        val settlements = mock(SettlementRepository::class.java)
        val ownership = mock(StoreOwnershipService::class.java)
        val store = mock(Store::class.java)
        val clock = Clock.fixed(Instant.parse("2026-03-05T00:00:00Z"), ZoneOffset.UTC)
        val service = SettlementService(settlements, orders, ownership, clock)
        `when`(ownership.findSellerStoreOrNull(1)).thenReturn(store)
        `when`(orders.sumTotalPriceByStoreAndStatusBetween(
            store, OrderStatus.PICKED_UP,
            LocalDate.of(2026, 3, 1).atStartOfDay(), LocalDate.of(2026, 4, 1).atStartOfDay(),
        )).thenReturn(1050L)
        val item = service.getSettlements(1, 2026, 3).settlements.single()
        assertEquals(32, item.platformFee)
        assertEquals(1018, item.settlementAmount)
    }
}
