package com.deuktemsiru.modules.store.application.dto

import com.deuktemsiru.modules.store.domain.BusinessInfo
import com.deuktemsiru.modules.store.domain.Store

// ── 판매자 가게 조회 응답 (GET /sellers/stores/my) ────────────────────────────
data class SellerStoreResponse(
    val storeId: Long,
    val name: String,
    val address: String,
    val phone: String?,
    val closingTime: String?,
    val isActive: Boolean,
    val isVerified: Boolean,
    val todayProductCount: Int,
    val pendingOrderCount: Int,
    val ratingAvg: Double,
    val reviewCount: Int,
)

// ── 가게 수정 요청 ─────────────────────────────────────────────────────────────
data class SellerUpdateStoreRequest(
    val description: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val closingTime: String? = null,
)

// ── 가게 등록 요청 (POST /sellers/stores) ────────────────────────────────────
data class CreateStoreRequest(
    val name: String,
    val description: String? = null,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val phone: String? = null,
    val categories: List<String>,
)

data class CreateStoreResponse(val storeId: Long, val name: String) {
    companion object {
        fun from(store: Store) = CreateStoreResponse(store.storeId, store.name)
    }
}

data class BusinessInfoRequest(
    val businessNumber: String,
    val businessName: String = "",
)

data class BusinessInfoResponse(
    val businessInfoId: Long,
    val businessNumber: String,
    val isVerified: Int,      // 0=미인증, 1=인증
    val isSiruVerified: Int,  // 0=미연동, 1=연동
    val siruStoreId: String?,
) {
    companion object {
        fun from(info: BusinessInfo) = BusinessInfoResponse(
            businessInfoId = info.businessInfoId,
            businessNumber = info.businessNumber,
            isVerified = if (info.isVerified) 1 else 0,
            isSiruVerified = if (info.isSiruVerified) 1 else 0,
            siruStoreId = info.siruStoreId,
        )
    }
}
