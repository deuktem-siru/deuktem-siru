package com.example.deuktemsiru_buyer.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.widget.Toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter

fun Context.toast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

fun Int.formatPrice(): String = "%,d원".format(this)

fun String.toHourMinute(): String = runCatching {
    val time = substringAfter("T", this).substringBefore(".")
    val parts = time.split(":")
    "%02d:%02d".format(parts[0].toInt(), parts.getOrElse(1) { "0" }.toInt())
}.getOrDefault(this)

fun formatCountdownSeconds(seconds: Long): String {
    val clamped = seconds.coerceAtLeast(0L)
    return "%02d:%02d".format(clamped / 60, clamped % 60)
}

fun generateQrBitmap(content: String, size: Int = 512): Bitmap? = runCatching {
    val hints = mapOf(EncodeHintType.MARGIN to 1)
    val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    val pixels = IntArray(size * size) { i ->
        if (matrix[i % size, i / size]) Color.BLACK else Color.WHITE
    }
    Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        .also { it.setPixels(pixels, 0, size, 0, 0, size, size) }
}.getOrNull()

fun orderStatusLabel(status: String) = when (status) {
    "PENDING" -> "접수 대기"
    "CONFIRMED" -> "접수 완료"
    "PREPARING" -> "준비중"
    "READY" -> "픽업 대기"
    "PICKED_UP" -> "픽업 완료"
    "COMPLETED" -> "완료"
    "CANCELLED" -> "취소됨"
    else -> status
}

fun formatDistanceMeters(distanceMeters: Int): String =
    if (distanceMeters >= 1000) "%.1fkm".format(distanceMeters / 1000.0) else "${distanceMeters}m"
