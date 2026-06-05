package com.deuktemsiru.modules.catalog.domain

import com.deuktemsiru.modules.store.domain.Store
import jakarta.persistence.*
import java.time.LocalDateTime
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp

@Entity
@Table(name = "menu_item")
class MenuItem(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val menuItemId: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    var store: Store,

    @Column(nullable = false, length = 100)
    var name: String,

    @Column(columnDefinition = "TEXT")
    var description: String? = null,

    @Column(nullable = false)
    var originalPrice: Int,

    @Column(length = 500)
    var imageUrl: String? = null,

    @Column(length = 500)
    var allergenInfo: String? = null,

    @Column(nullable = false)
    var isActive: Boolean = true,

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @UpdateTimestamp
    @Column(nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now(),
)
