package com.deuktemsiru.modules.notification.application.service

import com.deuktemsiru.common.nowDateTime
import com.deuktemsiru.modules.catalog.api.StoreAudience
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.notification.application.dto.SellerNotificationResponse
import com.deuktemsiru.modules.notification.application.dto.SendNotificationRequest
import com.deuktemsiru.modules.notification.adapter.out.persistence.NotificationRepository
import com.deuktemsiru.modules.notification.domain.Notification
import com.deuktemsiru.modules.notification.domain.NotificationType
import com.deuktemsiru.modules.order.api.OrderQueries
import com.deuktemsiru.modules.store.domain.Store
import com.deuktemsiru.modules.store.api.Stores
import java.time.Clock
import java.time.LocalDateTime
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class SellerNotificationService(
    private val orders: OrderQueries,
    private val notificationRepository: NotificationRepository,
    private val audience: StoreAudience,
    private val fcmService: FcmService,
    private val storeOwnershipService: Stores,
    private val clock: Clock,
) {
    // ── 알림 발송 ─────────────────────────────────────────────────────────────

    @Transactional
    fun sendNotification(sellerId: Long, req: SendNotificationRequest): SellerNotificationResponse {
        require(req.message.isNotBlank()) { "알림 내용을 입력해 주세요." }
        val store = storeOwnershipService.findSellerStore(sellerId)
        val recipients = notificationRecipients(store, req)
        var sent: Notification? = null
        recipients.forEach { member ->
            val notification = saveEventNotification(member, store, req.message)
            if (sent == null) sent = notification
        }
        return SellerNotificationResponse(
            id = sent?.notificationId ?: 0,
            storeId = store.storeId,
            storeName = store.name,
            message = req.message,
            sentAt = (sent?.createdAt ?: now()).toString(),
            recipientCount = recipients.size,
        )
    }

    fun getSellerNotifications(sellerId: Long): List<SellerNotificationResponse> {
        val store = storeOwnershipService.findSellerStore(sellerId)
        return notificationRepository.findByRelatedStoreIdAndTitleOrderByCreatedAtDesc(store.storeId, store.name)
            .groupBy { it.body to it.createdAt.toString().take(16) }
            .map { (_, notifications) ->
                val first = notifications.maxBy { it.createdAt }
                SellerNotificationResponse(
                    id = first.notificationId,
                    storeId = store.storeId,
                    storeName = store.name,
                    message = first.body,
                    sentAt = first.createdAt.toString(),
                    recipientCount = notifications.size,
                )
            }.sortedByDescending { it.sentAt }
    }

    private fun notificationRecipients(store: Store, req: SendNotificationRequest): List<Member> {
        req.radiusKm?.let { require(it > 0) { "알림 반경은 1km 이상이어야 합니다." } }
        val base = when (req.targetType.uppercase()) {
            "REGULAR" -> audience.followers(store).asSequence() +
                orders.customers(store).asSequence()
            "NEARBY" -> throw IllegalStateException("주변 알림은 회원 위치 정보가 없어 아직 사용할 수 없습니다.")
            else -> throw IllegalArgumentException("지원하지 않는 알림 대상: ${req.targetType}")
        }
        return base
            .filter { it.status }
            .distinctBy { it.memberId }
            .toList()
    }

    private fun saveEventNotification(member: Member, store: Store, message: String): Notification =
        notificationRepository.save(
            Notification(
                member = member,
                relatedStoreId = store.storeId,
                type = NotificationType.EVENT,
                title = store.name,
                body = message,
            )
        ).also { fcmService.sendToMember(member.memberId, it.title, it.body) }

    private fun now(): LocalDateTime = clock.nowDateTime()
}
