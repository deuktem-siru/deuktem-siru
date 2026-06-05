package com.deuktemsiru.modules.notification.application.dto

data class FcmTokenRequest(
    val token: String,
    val deviceInfo: String?,
)
