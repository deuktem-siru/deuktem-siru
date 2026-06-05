package com.example.deuktemsiru_seller.domain.product

import com.deuktemsiru.core.CommerceCore
import com.example.deuktemsiru_seller.util.toClockTime

data class PickupTimeState(
    var startMinutes: Int = 16 * 60 + 30,
    var endMinutes: Int = 18 * 60,
) {
    val isValid: Boolean get() = CommerceCore.validPickupMinutes(startMinutes, endMinutes)

    fun updateStart(minutes: Int, minDurationMinutes: Int) {
        startMinutes = minutes
        ensureEndAfterStart(minDurationMinutes)
    }

    fun updateEnd(minutes: Int): Boolean {
        if (!CommerceCore.validPickupMinutes(startMinutes, minutes)) return false
        endMinutes = minutes
        return true
    }

    fun ensureEndAfterStart(minDurationMinutes: Int) {
        if (!isValid) setDuration(minDurationMinutes)
    }

    fun setDuration(minutes: Int) {
        endMinutes = CommerceCore.endMinute(startMinutes, minutes)
    }

    val startLabel: String get() = startMinutes.toClockTime()
    val endLabel: String get() = endMinutes.toClockTime()
    val rangeLabel: String get() = "$startLabel - $endLabel"

    companion object {
        const val LAST_MINUTE_OF_DAY = 23 * 60 + 59
    }
}
