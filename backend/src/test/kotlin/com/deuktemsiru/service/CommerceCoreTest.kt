package com.deuktemsiru.service

import com.deuktemsiru.core.CommerceCore
import com.deuktemsiru.modules.order.api.OrderQueries
import com.deuktemsiru.modules.identity.api.Members
import com.deuktemsiru.modules.order.api.PaymentMethod
import com.deuktemsiru.modules.settlement.domain.Settlement
import com.deuktemsiru.modules.settlement.domain.SettlementStatus
import com.deuktemsiru.modules.order.application.service.requirePickupTimeWithinWindows
import com.deuktemsiru.modules.settlement.adapter.out.persistence.SettlementRepository
import com.deuktemsiru.modules.settlement.application.service.SettlementService
import com.deuktemsiru.modules.store.domain.Store
import com.deuktemsiru.modules.store.api.Stores
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*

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
        val orders = mock(OrderQueries::class.java)
        val settlements = mock(SettlementRepository::class.java)
        val ownership = mock(Stores::class.java)
        val store = mock(Store::class.java)
        val clock = Clock.fixed(Instant.parse("2026-03-05T00:00:00Z"), ZoneOffset.UTC)
        val service = SettlementService(settlements, mock(Members::class.java), orders, ownership, clock)
        `when`(ownership.findSellerStoreOrNull(1)).thenReturn(store)
        `when`(orders.pickedUpSales(
            store,
            LocalDate.of(2026, 3, 1).atStartOfDay(), LocalDate.of(2026, 4, 1).atStartOfDay(),
        )).thenReturn(1050L)
        val item = service.getSettlements(1, 2026, 3).settlements.single()
        assertEquals(32, item.platformFee)
        assertEquals(1018, item.settlementAmount)

        val start = LocalDate.of(2026, 3, 1)
        val end = LocalDate.of(2026, 3, 31)
        val paid = Settlement(1, store, PaymentMethod.SIRU, start, end, 516, 15, 501, SettlementStatus.COMPLETED)
        `when`(settlements.findByStoreAndPeriodStartAndPeriodEndOrderBySettlementIdDesc(store, start, end))
            .thenReturn(listOf(paid))
        val difference = service.getSettlements(1, 2026, 3).settlements.first()
        assertEquals(517, difference.settlementAmount)
        assertEquals(17, difference.platformFee)
    }
}
