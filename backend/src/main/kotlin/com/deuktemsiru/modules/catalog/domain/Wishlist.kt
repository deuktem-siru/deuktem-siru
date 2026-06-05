package com.deuktemsiru.modules.catalog.domain

import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.store.domain.Store
import jakarta.persistence.*
import java.time.LocalDateTime
import org.hibernate.annotations.CreationTimestamp

@Entity
@Table(
    name = "wishlist",
    uniqueConstraints = [UniqueConstraint(columnNames = ["member_id", "store_id"])]
)
class Wishlist(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val wishlistId: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    var member: Member,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    var store: Store,

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
