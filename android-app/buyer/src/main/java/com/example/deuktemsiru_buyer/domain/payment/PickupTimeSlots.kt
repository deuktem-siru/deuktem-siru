package com.example.deuktemsiru_buyer.domain.payment

import com.deuktemsiru.core.CommerceCore
import java.time.LocalTime
import java.time.format.DateTimeParseException

internal fun pickupTimeSlots(startTime: String?, endTime: String?): List<String> =
    CommerceCore.pickupSlots(startTime.toPickupLocalTime(), endTime.toPickupLocalTime()).map { it.toString() }

internal fun String?.toPickupLocalTime(): LocalTime? {
    val value = this?.substringAfter("T") ?: return null
    return try {
        LocalTime.parse(value)
    } catch (_: DateTimeParseException) {
        null
    }
}
