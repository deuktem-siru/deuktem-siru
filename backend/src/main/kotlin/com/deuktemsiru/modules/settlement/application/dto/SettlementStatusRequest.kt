package com.deuktemsiru.modules.settlement.application.dto

data class SettlementStatusRequest(
    /** COMPLETED(지급 완료) 또는 REJECTED(반려). */
    val status: String,
)
