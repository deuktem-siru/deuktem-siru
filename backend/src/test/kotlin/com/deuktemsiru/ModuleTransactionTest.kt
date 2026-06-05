package com.deuktemsiru

import com.deuktemsiru.modules.cart.application.service.CartService
import com.deuktemsiru.modules.catalog.adapter.out.persistence.ProductRepository
import com.deuktemsiru.modules.catalog.application.service.SellerCatalogService
import com.deuktemsiru.modules.catalog.domain.ProductStatus
import com.deuktemsiru.modules.identity.adapter.out.persistence.MemberRepository
import com.deuktemsiru.modules.identity.application.service.AuthService
import com.deuktemsiru.modules.identity.application.service.MemberService
import com.deuktemsiru.modules.notification.adapter.out.persistence.FcmTokenRepository
import com.deuktemsiru.modules.notification.application.service.FcmService
import com.deuktemsiru.modules.order.api.OrderStatus
import com.deuktemsiru.modules.order.application.dto.CreateOrderRequest
import com.deuktemsiru.modules.order.application.dto.OrderItemRequest
import com.deuktemsiru.modules.order.application.dto.UpdateOrderStatusRequest
import com.deuktemsiru.modules.order.application.service.OrderService
import com.deuktemsiru.modules.review.application.service.ReviewCreateRequest
import com.deuktemsiru.modules.review.application.service.ReviewService
import com.deuktemsiru.modules.settlement.application.service.SettlementService
import com.deuktemsiru.modules.settlement.domain.SettlementStatus
import com.deuktemsiru.modules.store.adapter.out.persistence.StoreRepository
import com.deuktemsiru.modules.store.application.service.SellerStoreService
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest(properties = [
    "spring.datasource.url=jdbc:h2:mem:modules;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.flyway.enabled=false",
    "spring.jpa.hibernate.ddl-auto=create-drop",
])
class ModuleTransactionTest @Autowired constructor(
    private val members: MemberRepository,
    private val stores: StoreRepository,
    private val products: ProductRepository,
    private val accounts: MemberService,
    private val orders: OrderService,
    private val catalog: SellerCatalogService,
    private val dashboard: SellerStoreService,
    private val cart: CartService,
    private val reviews: ReviewService,
    private val settlements: SettlementService,
    private val auth: AuthService,
    private val fcm: FcmService,
    private val tokens: FcmTokenRepository,
) {
    // Service calls commit separately so that each assertion sees persisted state.
    @Test
    fun `checkout rolls back on payment failure and prevents deletion until cancellation`() {
        val buyer = members.findByEmail("buyer@test.com").get().memberId
        val seller = members.findByEmail("bakery@test.com").get()
        val store = stores.findByOwner(seller).get()
        val product = products.findByStore(store).first { it.status == ProductStatus.AVAILABLE }
        val request = CreateOrderRequest(listOf(OrderItemRequest(product.productId, 1)), "SIRU")
        fun stock() = products.findById(product.productId).get().quantityRemaining
        fun pending() = dashboard.getStore(seller.memberId).pendingOrderCount
        val before = pending()

        accounts.unlinkSiru(buyer)
        assertThrows<IllegalArgumentException> { orders.createOrder(buyer, request) }
        assertEquals(product.quantityRemaining, stock())
        assertEquals(before, pending())

        val balance = accounts.linkSiru(buyer, "test").siruBalance
        val order = orders.createOrder(buyer, request)
        assertEquals(before + 1, pending())
        assertEquals(product.quantityRemaining - 1, stock())
        assertEquals(balance - order.totalPrice, accounts.findMember(buyer).siruBalance)
        assertThrows<IllegalArgumentException> { catalog.deleteProduct(seller.memberId, product.productId) }

        assertEquals("REFUNDED", orders.cancelOrder(buyer, order.orderId).payment.status)
        assertEquals(balance, accounts.findMember(buyer).siruBalance)
        assertEquals(product.quantityRemaining, stock())
        assertEquals(before, pending())
        catalog.deleteProduct(seller.memberId, product.productId)
        assertEquals(ProductStatus.DELETED, products.findById(product.productId).get().status)
    }

    @Test
    fun `pickup counts once and enables reviews and settlement`() {
        val buyer = members.findByEmail("buyer@test.com").get().memberId
        val seller = members.findByEmail("cafe@siheung.test").get()
        val store = stores.findByOwner(seller).get()
        val product = products.findByStore(store).first { it.status == ProductStatus.AVAILABLE }
        val previousOrders = accounts.getStats(buyer).totalOrders
        cart.addToCart(buyer, product.productId, 1)
        val item = cart.getCart(buyer).items.single()
        val order = orders.createOrder(buyer, CreateOrderRequest(listOf(OrderItemRequest(item.productId, item.quantity))))
        orders.updateOrderStatus(seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.CONFIRMED))
        val pickedUp = orders.confirmPickupCode(seller.memberId, order.orderId, order.pickupCode!!)
        orders.updateOrderStatus(seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.PICKED_UP))
        assertEquals(previousOrders + 1, accounts.getStats(buyer).totalOrders)

        reviews.createReview(buyer, ReviewCreateRequest(store.storeId, order.orderId, 5, "픽업 완료"))
        val review = reviews.getStoreReviews(store.storeId, 0, 10).reviews.single()
        assertEquals(5.0, dashboard.getStore(seller.memberId).ratingAvg)
        reviews.deleteReview(review.reviewId, buyer)
        assertEquals(0, dashboard.getStore(seller.memberId).reviewCount)

        val date = LocalDateTime.parse(pickedUp.createdAt)
        val request = settlements.requestWithdrawal(seller.memberId, date.year, date.monthValue)
        assertEquals(order.totalPrice, request.totalSales)
        val paid = settlements.updateSettlementStatus(request.settlementId, SettlementStatus.COMPLETED)
        assertEquals("COMPLETED", paid.status)
        assertThrows<IllegalStateException> {
            settlements.updateSettlementStatus(request.settlementId, SettlementStatus.REJECTED)
        }
    }

    @Test
    fun `logout deactivates registered push token`() {
        val buyer = members.findByEmail("buyer@test.com").get().memberId
        fcm.registerToken(buyer, "module-test", null)
        auth.logout(buyer)
        assertFalse(tokens.findByToken("module-test").get().isActive)
    }
}
