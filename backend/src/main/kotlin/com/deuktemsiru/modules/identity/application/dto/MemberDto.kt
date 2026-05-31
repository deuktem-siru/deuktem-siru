package com.deuktemsiru.modules.identity.application.dto

import com.deuktemsiru.modules.identity.api.MemberRole
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.identity.domain.MemberGender
import com.deuktemsiru.modules.identity.domain.MemberStats
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate
import java.time.LocalDateTime

// ── GET /members/me/notification-settings ─────────────────────────────────────
data class NotificationSettingsResponse(
    // 소비자 전용
    val newProduct: Boolean?,
    val pickupReminder: Boolean?,
    val orderConfirmed: Boolean?,
    // 판매자 전용
    val newOrder: Boolean?,
    val pickupComplete: Boolean?,
    val soldOut: Boolean?,
    // 공통
    val event: Boolean,
) {
    companion object {
        fun from(member: Member) = NotificationSettingsResponse(
            newProduct = member.notifNewProduct.takeIf { member.role == MemberRole.CONSUMER },
            pickupReminder = member.notifPickupReminder.takeIf { member.role == MemberRole.CONSUMER },
            orderConfirmed = member.notifOrderConfirmed.takeIf { member.role == MemberRole.CONSUMER },
            newOrder = member.notifNewOrder.takeIf { member.role == MemberRole.SELLER },
            pickupComplete = member.notifPickupComplete.takeIf { member.role == MemberRole.SELLER },
            soldOut = member.notifSoldOut.takeIf { member.role == MemberRole.SELLER },
            event = member.notifEvent,
        )
    }
}

// ── PUT /members/me/notification-settings ─────────────────────────────────────
data class UpdateNotificationSettingsRequest(
    val newProduct: Boolean? = null,
    val pickupReminder: Boolean? = null,
    val orderConfirmed: Boolean? = null,
    val newOrder: Boolean? = null,
    val pickupComplete: Boolean? = null,
    val soldOut: Boolean? = null,
    val event: Boolean? = null,
)

// ── GET /members/me ───────────────────────────────────────────────────────────
data class MemberResponse(
    val memberId: Long,
    val email: String,
    val nickname: String,
    val name: String,
    val role: MemberRole,
    val profileImageUrl: String?,
    val phone: String?,
    val gender: MemberGender?,
    val birth: LocalDate?,
    val status: Int,          // 1=활성, 0=비활성 (ERD tinyint 기준)
    @get:JsonProperty("isSiruLinked")
    val isSiruLinked: Boolean,
    val siruBalance: Int,
    val createdAt: LocalDateTime,
) {
    companion object {
        fun from(member: Member) = MemberResponse(
            memberId = member.memberId,
            email = member.email,
            nickname = member.nickname,
            name = member.name,
            role = member.role,
            profileImageUrl = member.profileImageUrl,
            phone = member.phone,
            gender = member.gender,
            birth = member.birth,
            status = if (member.status) 1 else 0,
            isSiruLinked = member.isSiruLinked,
            siruBalance = member.siruBalance,
            createdAt = member.createdAt,
        )
    }
}

// ── GET /members/me/stats ─────────────────────────────────────────────────────
data class MemberStatsResponse(
    val totalSavedAmount: Int,
    val totalCarbonSavedKg: Double,
    val totalOrders: Int,
    val grade: String,
    val points: Int,
    val couponCount: Int,
) {
    companion object {
        fun from(stats: MemberStats) = MemberStatsResponse(
            totalSavedAmount = stats.totalSavedAmount,
            totalCarbonSavedKg = stats.totalCarbonSavedKg,
            totalOrders = stats.totalOrders,
            grade = ecoGrade(stats.totalOrders),
            points = stats.totalSavedAmount / 10,
            // ponytail: 쿠폰 도메인이 생기면 실제 사용 가능 쿠폰 수로 교체한다.
            couponCount = 0,
        )

        fun empty() = MemberStatsResponse(
            totalSavedAmount = 0,
            totalCarbonSavedKg = 0.0,
            totalOrders = 0,
            grade = ecoGrade(0),
            points = 0,
            couponCount = 0,
        )

        private fun ecoGrade(totalOrders: Int): String = when {
            totalOrders >= 30 -> "FOREST"
            totalOrders >= 15 -> "TREE"
            totalOrders >= 5 -> "SPROUT"
            else -> "SEEDLING"
        }
    }
}

data class MemberUpdateRequest(
    val nickname: String? = null,
    val phone: String? = null,
)
