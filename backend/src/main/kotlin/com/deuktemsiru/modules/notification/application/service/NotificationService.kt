package com.deuktemsiru.modules.notification.application.service

import com.deuktemsiru.common.orNotFound
import com.deuktemsiru.modules.identity.api.Members
import com.deuktemsiru.modules.notification.application.dto.NotificationResponse
import com.deuktemsiru.modules.notification.adapter.out.persistence.NotificationRepository
import com.deuktemsiru.modules.notification.domain.Notification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class NotificationListResult(
    val notifications: List<NotificationResponse>,
    val unreadCount: Int,
)

@Service
@Transactional(readOnly = true)
class NotificationService(
    private val notificationRepository: NotificationRepository,
    private val memberService: Members,
) {

    fun getNotifications(memberId: Long): NotificationListResult {
        val member = memberService.findMember(memberId)
        val list = notificationRepository.findByMemberOrderByCreatedAtDesc(member)
        return NotificationListResult(
            notifications = list.map { NotificationResponse.from(it) },
            unreadCount = list.count { !it.isRead },
        )
    }

    @Transactional
    fun markAsRead(memberId: Long, notificationId: Long) {
        val notification = findOwnedNotification(memberId, notificationId)
        notification.isRead = true
    }

    @Transactional
    fun deleteNotification(memberId: Long, notificationId: Long) {
        val notification = findOwnedNotification(memberId, notificationId)
        notificationRepository.delete(notification)
    }

    private fun findOwnedNotification(memberId: Long, notificationId: Long): Notification =
        notificationRepository.findById(notificationId)
            .orNotFound("알림을 찾을 수 없습니다.")
            .also { require(it.member.memberId == memberId) { "접근 권한이 없습니다." } }
}
