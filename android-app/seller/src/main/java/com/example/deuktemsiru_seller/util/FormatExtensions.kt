package com.example.deuktemsiru_seller.util

import android.app.TimePickerDialog
import android.content.Context
import android.widget.Toast
import retrofit2.HttpException
import java.util.Locale

fun Int.toWon(): String = "%,d원".format(Locale.KOREA, this)

fun Int.toClockTime(): String = "%02d:%02d".format(Locale.KOREA, this / 60, this % 60)

fun String.toClockMinutes(defaultHour: Int = 21, defaultMinute: Int = 0): Int {
    val parts = split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: defaultHour
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: defaultMinute
    return hour * 60 + minute
}

fun Context.showTimePicker(initialMinutes: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(
        this,
        { _, hour, minute -> onPicked(hour * 60 + minute) },
        initialMinutes / 60,
        initialMinutes % 60,
        true,
    ).show()
}

fun Context.toast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

fun Throwable.failureMessage(actionLabel: String): String {
    if (this !is HttpException) return "${actionLabel}에 실패했어요."
    val detail = response()?.errorBody()?.string()
        ?.let { Regex(""""message"\s*:\s*"([^"]+)"""").find(it)?.groupValues?.getOrNull(1) }
    return if (detail.isNullOrBlank()) "${actionLabel}에 실패했어요. (${code()})"
    else "${actionLabel}에 실패했어요. $detail"
}

fun Throwable.isSellerAuthFailure(): Boolean =
    this is HttpException && code() in listOf(401, 403)
