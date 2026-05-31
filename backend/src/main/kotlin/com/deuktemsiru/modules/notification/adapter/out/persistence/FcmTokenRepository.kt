package com.deuktemsiru.modules.notification.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.notification.domain.FcmToken
import java.util.Optional
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface FcmTokenRepository : JpaRepository<FcmToken, Long> {
    fun findByToken(token: String): Optional<FcmToken>
    fun findByMemberAndIsActiveTrue(member: Member): List<FcmToken>

    /** 특정 회원의 모든 FCM Token 비활성화 (로그아웃) */
    @Modifying
    @Query("UPDATE FcmToken ft SET ft.isActive = false WHERE ft.member = :member")
    fun deactivateAllByMember(member: Member)
}
