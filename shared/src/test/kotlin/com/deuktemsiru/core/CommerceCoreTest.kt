package com.deuktemsiru.core

import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommerceCoreTest {
    private val minute = 60_000_000_000L
    private val day = 1440L * minute

    @Test
    fun discountTruncatesWithoutOverflow() {
        assertEquals(600, CommerceCore.discountPrice(1001, 40))
        assertEquals(2_126_008_810, CommerceCore.discountPrice(Int.MAX_VALUE, 1))
        assertEquals(99, CommerceCore.discountRate(Int.MAX_VALUE, 1))
        assertEquals(40, CommerceCore.discountRate(1001, 600))
        assertEquals(0, CommerceCore.discountRate(0, 0))
        assertEquals(0, CommerceCore.discountPrice(100, -1))
        assertEquals(0, CommerceCore.discountPrice(100, 101))
        assertEquals(0, CommerceCore.discountPrice(0, 10))
        assertEquals(0, CommerceCore.discountRate(100, -1))
        assertEquals(0, CommerceCore.discountRate(100, 100))
        assertFalse(CommerceCore.validPrice(1, CommerceCore.discountPrice(1, 99)))
        assertFalse(CommerceCore.validPrice(100, 100))
        assertFalse(CommerceCore.validPrice(100, 0))
        assertTrue(CommerceCore.validPrice(100, 99))
    }

    @Test
    fun onlySellerUpdatesAllowKnownNoOps() {
        val allowedChanges = setOf(1 to 2, 1 to 4, 2 to 3, 2 to 4)
        for (from in 0..5) {
            for (to in 0..5) {
                val changes = (from to to) in allowedChanges
                val repeats = from in 1..4 && from == to
                assertEquals(changes, CommerceCore.transition(from, to, false), "from=$from to=$to repeat=false")
                assertEquals(changes || repeats, CommerceCore.transition(from, to, true), "from=$from to=$to repeat=true")
            }
        }
        assertTrue(CommerceCore.canTransition("PENDING", "CONFIRMED"))
        assertTrue(CommerceCore.canTransition("CONFIRMED", "PICKED_UP"))
        assertFalse(CommerceCore.canTransition("PENDING", "PICKED_UP"))
        assertFalse(CommerceCore.canTransition("CANCELLED", "CANCELLED"))
        assertTrue(CommerceCore.canTransition("CANCELLED", "CANCELLED", allowRepeat = true))
        assertFalse(CommerceCore.canTransition("UNKNOWN", "UNKNOWN", allowRepeat = true))
    }

    @Test
    fun monthlyFeeRounding() {
        val inputs = listOf(0, 16, 17, 49, 50, 150, Int.MAX_VALUE)
        val expected = listOf(0, 0, 1, 1, 2, 5, 64_424_509)
        assertEquals(expected, inputs.map(CommerceCore::settlementFee))
        assertEquals(0, CommerceCore.fee(-100))
        assertFailsWith<IllegalArgumentException> {
            CommerceCore.settlementFee(-1)
        }
    }

    @Test
    fun productNeedsDurationButIntersectionCanBeASinglePoint() {
        assertTrue(CommerceCore.validWindow(0L, minute))
        assertFalse(CommerceCore.validWindow(minute, minute))
        assertFalse(CommerceCore.validWindow(-1L, minute))
        assertFalse(CommerceCore.validWindow(0L, day))
        assertEquals(minute, CommerceCore.bound(-1L, minute, false))

        val start = CommerceCore.bound(0L, minute, true)
        val end = CommerceCore.bound(minute, 2L * minute, false)
        assertTrue(CommerceCore.contains(start, end, minute))
        assertFalse(CommerceCore.contains(start, end, minute + 1L))
        assertEquals(1, CommerceCore.slot(start, end, 0))
        assertEquals(-1, CommerceCore.slot(start, end, 1))
        assertEquals(-1, CommerceCore.slot(end + 1L, end, 0))

        val intersected = CommerceCore.intersect(
            listOf(
                CommerceCore.Window(LocalTime.of(10, 0), LocalTime.of(12, 0)),
                CommerceCore.Window(LocalTime.of(12, 0), LocalTime.of(14, 0)),
            ),
        )
        assertEquals(CommerceCore.Window(LocalTime.NOON, LocalTime.NOON), intersected)
        assertEquals(listOf(LocalTime.NOON), CommerceCore.pickupSlots(intersected.start, intersected.end))
    }

    @Test
    fun slotsIncludeDeadlineOnceAndNeverWrap() {
        assertEquals(1439, CommerceCore.slot(0L, day - 1L, 48))
        assertEquals(-1, CommerceCore.slot(0L, day - 1L, 49))
        assertEquals(1439, CommerceCore.slot(-1L, day - 1L, 0))
        assertEquals(-1, CommerceCore.slot(-1L, day - 1L, 1))
        assertEquals(1, CommerceCore.slot(1L, 31L * minute, 0))
        assertEquals(-1, CommerceCore.slot(1L, minute - 1L, 0))
        assertEquals(1439, CommerceCore.endMinute(1430, 60))
        assertEquals(1439, CommerceCore.endMinute(Int.MAX_VALUE, 10))
        assertEquals(0, CommerceCore.endMinute(Int.MIN_VALUE, -10))

        assertTrue(CommerceCore.validPickupWindow(LocalTime.of(10, 0), LocalTime.of(12, 0)))
        assertFalse(CommerceCore.validPickupWindow(LocalTime.of(12, 0), LocalTime.of(12, 0)))
        assertTrue(CommerceCore.validPickupMinutes(600, 720))
        assertFalse(CommerceCore.validPickupMinutes(720, 720))
        assertTrue(CommerceCore.allowsPickup(LocalTime.of(10, 0), LocalTime.of(12, 0), LocalTime.of(12, 0)))
        assertEquals(emptyList(), CommerceCore.pickupSlots(LocalTime.of(10, 0), null))
    }
}
