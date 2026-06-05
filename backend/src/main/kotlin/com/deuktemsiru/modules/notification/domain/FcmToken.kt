package com.deuktemsiru.modules.notification.domain

import com.deuktemsiru.modules.identity.domain.Member
import jakarta.persistence.*
import java.time.LocalDateTime
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp

@Entity
@Table(name = "fcm_token")
class FcmToken(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val fcmTokenId: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    var member: Member,

    @Column(nullable = false, length = 500, unique = true)
    var token: String,

    @Column(length = 100)
    var deviceInfo: String? = null,

    @Column(nullable = false)
    var isActive: Boolean = true,

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @UpdateTimestamp
    @Column(nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now(),
)
