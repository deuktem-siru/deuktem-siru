package com.deuktemsiru.modules.store.application.service

import com.deuktemsiru.common.orNotFound
import com.deuktemsiru.common.toEnumOrNull
import com.deuktemsiru.modules.identity.api.MemberRole
import com.deuktemsiru.modules.identity.api.Members
import com.deuktemsiru.modules.store.api.Stores
import com.deuktemsiru.modules.store.adapter.out.persistence.StoreRepository
import com.deuktemsiru.modules.store.domain.CategoryType
import com.deuktemsiru.modules.store.domain.Store
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Service
class StoreOwnershipService(
    private val memberService: Members,
    private val storeRepository: StoreRepository,
) : Stores {
    override fun count() = storeRepository.count()

    override fun findStore(storeId: Long) =
        storeRepository.findById(storeId).orNotFound("가게를 찾을 수 없습니다.")

    override fun visibleStores(category: String?) =
        (category?.toEnumOrNull<CategoryType>()?.let { storeRepository.findByCategory(it) }
            ?: storeRepository.findAll()).filter { it.isVerified }

    @Transactional(propagation = Propagation.MANDATORY)
    override fun updateRating(storeId: Long, reviewCount: Int, average: Double) {
        val store = findStore(storeId)
        store.reviewCount = reviewCount
        store.ratingAvg = average
    }

    override fun findSellerStore(sellerId: Long): Store =
        findSellerStoreOrNull(sellerId) ?: throw NoSuchElementException("등록된 가게가 없습니다.")

    override fun findSellerStoreOrNull(sellerId: Long): Store? {
        val seller = memberService.findMember(sellerId)
        require(seller.role == MemberRole.SELLER) { "판매자 계정만 처리할 수 있습니다." }
        return storeRepository.findByOwner(seller).orElse(null)
    }
}
