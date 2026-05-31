package com.deuktemsiru.modules.order.domain

import com.deuktemsiru.modules.catalog.domain.Product
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.order.api.OrderStatus
import com.deuktemsiru.modules.store.domain.Store
import jakarta.persistence.*
import java.time.LocalDateTime
import java.time.LocalTime
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp

@Entity
@Table(name = "orders", uniqueConstraints = [
    UniqueConstraint(name = "uk_orders_consumer_request", columnNames = ["consumer_id", "request_id"]),
])
class Orders(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val orderId: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consumer_id", nullable = false)
    var consumer: Member,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    var store: Store,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: OrderStatus = OrderStatus.PENDING,

    @Column(nullable = false)
    var totalPrice: Int = 0,

    @Column(length = 10, unique = true)
    var pickupCode: String? = null,

    var pickupTime: LocalTime? = null,

    @Column(name = "request_id")
    val requestId: java.util.UUID? = null,

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @UpdateTimestamp
    @Column(nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now(),

    @OneToMany(mappedBy = "order", cascade = [CascadeType.ALL], orphanRemoval = true)
    val items: MutableList<OrderItem> = mutableListOf(),
)

@Entity
@Table(name = "order_item")
class OrderItem(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val orderItemId: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    var order: Orders,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    var product: Product,

    @Column(nullable = false)
    var quantity: Int,

    @Column(nullable = false)
    var unitPrice: Int,
)
