package com.deuktemsiru.modules.cart.domain

import com.deuktemsiru.modules.catalog.domain.Product
import com.deuktemsiru.modules.identity.domain.Member
import jakarta.persistence.*
import java.time.LocalDateTime
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp

@Entity
@Table(
    name = "cart_item",
    uniqueConstraints = [UniqueConstraint(columnNames = ["member_id", "product_id"])],
)
class CartItem(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val cartItemId: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    var member: Member,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    var product: Product,

    @Column(nullable = false)
    var quantity: Int,

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @UpdateTimestamp
    @Column(nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now(),
)
