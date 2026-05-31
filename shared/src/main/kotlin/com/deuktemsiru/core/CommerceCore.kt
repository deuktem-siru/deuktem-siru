package com.deuktemsiru.core

import java.time.LocalTime

/**
 * Pure commerce policies shared by Spring Boot and both Android apps.
 * Prices are whole won; internal time calculations use local nanoseconds since midnight.
 */
object CommerceCore {
    private const val NANOS_PER_MINUTE = 60_000_000_000L
    private const val NANOS_PER_DAY = 1440L * NANOS_PER_MINUTE

    private const val STATUS_PENDING = 1
    private const val STATUS_CONFIRMED = 2
    private const val STATUS_PICKED_UP = 3
    private const val STATUS_CANCELLED = 4

    fun discountPrice(original: Int, rate: Int): Int {
        if (original <= 0 || rate !in 0..100) {
            return 0
        }
        return (original.toLong() * (100 - rate).toLong() / 100L).toInt()
    }

    fun validPrice(original: Int, price: Int): Boolean =
        price > 0 && price < original

    fun discountRate(original: Int, price: Int): Int {
        if (original <= 0 || price < 0 || price >= original) {
            return 0
        }
        return ((original.toLong() - price.toLong()) * 100L / original.toLong()).toInt()
    }

    fun endMinute(start: Int, duration: Int): Int =
        (start.toLong() + duration.toLong()).coerceIn(0L, 1439L).toInt()

    /** Round 3% of the entire monthly total once, with half-won ties rounded up. */
    fun settlementFee(sales: Int): Int {
        require(sales >= 0) { "매출액은 음수일 수 없습니다." }
        return fee(sales)
    }

    fun canTransition(current: String, next: String, allowRepeat: Boolean = false): Boolean =
        transition(statusId(current), statusId(next), allowRepeat)

    private fun statusId(status: String): Int = when (status) {
        "PENDING" -> STATUS_PENDING
        "CONFIRMED" -> STATUS_CONFIRMED
        "PICKED_UP" -> STATUS_PICKED_UP
        "CANCELLED" -> STATUS_CANCELLED
        else -> 0
    }

    fun validPickupWindow(start: LocalTime, end: LocalTime): Boolean =
        validWindow(start.toNanoOfDay(), end.toNanoOfDay())

    fun validPickupMinutes(start: Int, end: Int): Boolean =
        validWindow(start.toLong() * NANOS_PER_MINUTE, end.toLong() * NANOS_PER_MINUTE)

    fun allowsPickup(start: LocalTime, end: LocalTime, selected: LocalTime): Boolean =
        contains(start.toNanoOfDay(), end.toNanoOfDay(), selected.toNanoOfDay())

    data class Window(val start: LocalTime? = null, val end: LocalTime? = null)

    fun intersect(windows: Iterable<Window>): Window {
        var start = -1L
        var end = -1L
        for (window in windows) {
            start = bound(start, window.start?.toNanoOfDay() ?: -1L, true)
            end = bound(end, window.end?.toNanoOfDay() ?: -1L, false)
        }
        return Window(
            start.takeIf { it >= 0L }?.let(LocalTime::ofNanoOfDay),
            end.takeIf { it >= 0L }?.let(LocalTime::ofNanoOfDay),
        )
    }

    fun pickupSlots(start: LocalTime?, end: LocalTime?): List<LocalTime> {
        if (end == null) return emptyList()
        return buildList {
            while (true) {
                val minute = slot(start?.toNanoOfDay() ?: -1L, end.toNanoOfDay(), size)
                if (minute < 0) break
                add(LocalTime.ofNanoOfDay(minute.toLong() * NANOS_PER_MINUTE))
            }
        }
    }

    /** Explicit wire IDs independent of caller enum ordering. */
    internal fun transition(current: Int, next: Int, allowRepeat: Boolean): Boolean = when {
        current == STATUS_PENDING && (next == STATUS_CONFIRMED || next == STATUS_CANCELLED) -> true
        current == STATUS_CONFIRMED && (next == STATUS_PICKED_UP || next == STATUS_CANCELLED) -> true
        current in STATUS_PENDING..STATUS_CANCELLED -> allowRepeat && current == next
        else -> false
    }

    internal fun fee(sales: Int): Int =
        ((sales.coerceAtLeast(0).toLong() * 3L + 50L) / 100L).toInt()

    internal fun validWindow(start: Long, end: Long): Boolean =
        start in 0L..<end && end < NANOS_PER_DAY

    internal fun contains(start: Long, end: Long, selected: Long): Boolean =
        selected in start..end

    /** Intersect two lower or two upper bounds. -1 denotes an unspecified value. */
    internal fun bound(a: Long, b: Long, lower: Boolean): Long =
        if (a < 0L || b < 0L || lower) maxOf(a, b) else minOf(a, b)

    /** Minute labels must be inside the exact window. -1 ends iteration. */
    internal fun slot(start: Long, end: Long, index: Int): Int {
        if (end !in 0L until NANOS_PER_DAY || start > end || index < 0) {
            return -1
        }
        val last = end / NANOS_PER_MINUTE
        val first = if (start < 0L) {
            last
        } else {
            (start + NANOS_PER_MINUTE - 1L) / NANOS_PER_MINUTE
        }
        val next = first + 30L * index.toLong()
        return when {
            next <= last -> next.toInt()
            index > 0 && next - 30L < last -> last.toInt()
            else -> -1
        }
    }
}
