package com.deuktemsiru.modules.catalog.application.dto

import com.deuktemsiru.common.toEnumOrThrow
import com.deuktemsiru.modules.catalog.domain.MenuItem
import com.deuktemsiru.modules.catalog.domain.Product
import com.deuktemsiru.modules.catalog.domain.ProductStatus

// ── 상품 등록 요청 ─────────────────────────────────────────────────────────────
data class SaleItemRequest(
    val menuItemId: Long? = null,
    val name: String,
    val discountPrice: Int,
    val originalPrice: Int,
    val quantityTotal: Int,
    val madeAt: String? = null,
    val pickupStart: String,
    val pickupEnd: String,
    val availableDate: String,
    val allergenInfo: String? = null,
    val discountRate: Int? = null,
)

data class UpdateSaleStatusRequest(
    val status: String,
)

data class UpdateSaleItemRequest(
    val originalPrice: Int? = null,
    val discountPrice: Int? = null,
    val quantityRemaining: Int? = null,
)

// ── 판매자 상품 목록 응답 (GET /sellers/products) ─────────────────────────────
data class SellerSaleItemResponse(
    val productId: Long,
    val name: String,
    val originalPrice: Int,
    val discountPrice: Int,
    val quantityTotal: Int,
    val quantityRemaining: Int,
    val status: String,
    val pickupStart: String,
    val pickupEnd: String,
) {
    companion object {
        fun from(product: Product) = SellerSaleItemResponse(
            productId = product.productId,
            name = product.name,
            originalPrice = product.originalPrice,
            discountPrice = product.discountPrice,
            quantityTotal = product.quantityTotal,
            quantityRemaining = product.quantityRemaining,
            status = product.status.name,
            pickupStart = product.pickupStart.toString(),
            pickupEnd = product.pickupEnd.toString(),
        )
    }
}

// ── 메뉴 마스터 요청/응답 ──────────────────────────────────────────────────────
data class SellerMenuItemRequest(
    val name: String,
    val description: String? = null,
    val originalPrice: Int,
    val allergenInfo: String? = null,
)

data class SellerMenuItemUpdateRequest(
    val name: String? = null,
    val originalPrice: Int? = null,
)

data class SellerMenuItemResponse(
    val menuItemId: Long,
    val name: String,
    val imageUrl: String?,
    val originalPrice: Int,
    val allergenInfo: String?,
    val isActive: Boolean,
) {
    companion object {
        fun from(item: MenuItem) = SellerMenuItemResponse(
            menuItemId = item.menuItemId,
            name = item.name,
            imageUrl = item.imageUrl,
            originalPrice = item.originalPrice,
            allergenInfo = item.allergenInfo,
            isActive = item.isActive,
        )
    }
}

internal fun String.toProductStatus(): ProductStatus = toEnumOrThrow("판매 상태")
