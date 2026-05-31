package com.deuktemsiru.modules.notification.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.notification.domain.Notification

interface NotificationRepository : JpaRepository<Notification, Long> {
    fun findByMemberOrderByCreatedAtDesc(member: Member): List<Notification>
    fun findByRelatedStoreIdAndTitleOrderByCreatedAtDesc(relatedStoreId: Long, title: String): List<Notification>
}
