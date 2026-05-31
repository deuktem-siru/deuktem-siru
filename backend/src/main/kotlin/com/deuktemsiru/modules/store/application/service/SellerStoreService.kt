package com.deuktemsiru.modules.store.application.service

import com.deuktemsiru.common.toEnumOrThrow
import com.deuktemsiru.common.toLocalTimeOrThrow
import com.deuktemsiru.common.today
import com.deuktemsiru.modules.identity.api.MemberRole
import com.deuktemsiru.modules.identity.api.Members
import com.deuktemsiru.modules.store.api.AvailableProducts
import com.deuktemsiru.modules.store.api.PendingOrders
import com.deuktemsiru.modules.store.application.dto.CreateStoreRequest
import com.deuktemsiru.modules.store.application.dto.SellerStoreResponse
import com.deuktemsiru.modules.store.application.dto.SellerUpdateStoreRequest
import com.deuktemsiru.modules.store.adapter.out.persistence.BusinessInfoRepository
import com.deuktemsiru.modules.store.adapter.out.persistence.StoreCategoryRepository
import com.deuktemsiru.modules.store.adapter.out.persistence.StoreRepository
import com.deuktemsiru.modules.store.domain.BusinessInfo
import com.deuktemsiru.modules.store.domain.CategoryType
import com.deuktemsiru.modules.store.domain.Store
import com.deuktemsiru.modules.store.domain.StoreCategory
import com.deuktemsiru.modules.store.domain.StoreImage
import java.time.Clock
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class SellerStoreService(
    private val storeRepository: StoreRepository,
    private val storeCategoryRepository: StoreCategoryRepository,
    private val businessInfoRepository: BusinessInfoRepository,
    private val memberService: Members,
    private val storeOwnershipService: StoreOwnershipService,
    private val availableProducts: AvailableProducts,
    private val pendingOrders: PendingOrders,
    private val clock: Clock,
) {
    // ── 가게 조회/수정 ────────────────────────────────────────────────────────

    fun getStore(sellerId: Long): SellerStoreResponse {
        val store = storeOwnershipService.findSellerStore(sellerId)
        val today = today()
        val todayProductCount = availableProducts.availableCount(store, today)
        val pendingOrderCount = pendingOrders.pendingCount(store)
        return SellerStoreResponse(
            storeId = store.storeId,
            name = store.name,
            address = store.address,
            phone = store.phone,
            closingTime = store.closingTime,
            isActive = store.isActive,
            isVerified = store.isVerified,
            todayProductCount = todayProductCount,
            pendingOrderCount = pendingOrderCount,
            ratingAvg = store.ratingAvg,
            reviewCount = store.reviewCount,
        )
    }

    @Transactional
    fun updateStore(sellerId: Long, req: SellerUpdateStoreRequest): SellerStoreResponse {
        val store = storeOwnershipService.findSellerStore(sellerId)
        req.description?.let { store.description = it }
        req.address?.takeIf { it.isNotBlank() }?.let { store.address = it }
        req.phone?.let { store.phone = it }
        req.closingTime?.takeIf { it.isNotBlank() }?.let {
            it.toLocalTimeOrThrow("마감 시간")
            store.closingTime = it
        }
        return getStore(sellerId)
    }

    @Transactional
    fun createStore(
        sellerId: Long,
        req: CreateStoreRequest,
        thumbnailUrl: String? = null,
        imageUrls: List<String> = emptyList(),
    ): Store {
        val seller = memberService.findMember(sellerId)
        require(seller.role == MemberRole.SELLER) { "판매자 계정만 가게를 등록할 수 있습니다." }
        require(!storeRepository.existsByOwner(seller)) { "이미 등록된 가게가 있습니다." }
        val store = storeRepository.save(
            Store(
                owner = seller,
                name = req.name,
                description = req.description,
                address = req.address,
                latitude = req.latitude,
                longitude = req.longitude,
                phone = req.phone,
                thumbnailUrl = thumbnailUrl,
            )
        )
        req.categories.forEach { cat ->
            val categoryType = cat.toEnumOrThrow<CategoryType>("카테고리")
            storeCategoryRepository.save(StoreCategory(store = store, category = categoryType))
        }
        imageUrls.forEachIndexed { index, imageUrl ->
            store.images += StoreImage(store = store, imageUrl = imageUrl, displayOrder = index)
        }
        return store
    }

    // ── 사업자 정보 등록 ──────────────────────────────────────────────────────

    @Transactional
    fun registerBusinessInfo(sellerId: Long, businessNumber: String, businessName: String = ""): BusinessInfo {
        val member = memberService.findMember(sellerId)
        require(member.role == MemberRole.SELLER) { "판매자 계정만 사업자 정보를 등록할 수 있습니다." }
        require(businessNumber.isNotBlank()) { "사업자 번호를 입력해 주세요." }
        val info = businessInfoRepository.findByMember(member).orElseGet {
            BusinessInfo(
                member = member,
                businessName = businessName.ifBlank { businessNumber },
                businessNumber = businessNumber,
                isVerified = false,
            )
        }
        info.businessNumber = businessNumber
        if (businessName.isNotBlank()) info.businessName = businessName
        info.isVerified = false
        info.verifiedAt = null
        return businessInfoRepository.save(info)
    }

    private fun today() = clock.today()
}
