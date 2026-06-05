package com.deuktemsiru.modules.store.application.service

import com.deuktemsiru.common.nowDateTime
import com.deuktemsiru.common.orNotFound
import com.deuktemsiru.modules.store.application.dto.BusinessVerificationResponse
import com.deuktemsiru.modules.store.application.dto.StoreVerificationResponse
import com.deuktemsiru.modules.store.adapter.out.persistence.BusinessInfoRepository
import com.deuktemsiru.modules.store.adapter.out.persistence.StoreRepository
import java.time.Clock
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 사업자 정보와 매장 승인 처리.
 * 관리자 콘솔은 범위 밖이라 운영자가 `AdminController`를 직접 호출한다.
 */
@Service
@Transactional
class AdminService(
    private val businessInfoRepository: BusinessInfoRepository,
    private val storeRepository: StoreRepository,
    private val clock: Clock,
) {
    fun verifyBusiness(businessInfoId: Long, approved: Boolean, siruApproved: Boolean?): BusinessVerificationResponse {
        val info = businessInfoRepository.findById(businessInfoId).orNotFound("사업자 정보를 찾을 수 없습니다.")
        info.isVerified = approved
        info.verifiedAt = if (approved) clock.nowDateTime() else null
        siruApproved?.let { info.isSiruVerified = it }
        if (!approved) info.isSiruVerified = false
        return BusinessVerificationResponse.from(info)
    }

    fun verifyStore(storeId: Long, approved: Boolean): StoreVerificationResponse {
        val store = storeRepository.findById(storeId).orNotFound("가게를 찾을 수 없습니다.")
        store.isVerified = approved
        return StoreVerificationResponse.from(store)
    }
}
