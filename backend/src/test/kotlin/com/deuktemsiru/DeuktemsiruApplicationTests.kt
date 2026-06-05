package com.deuktemsiru

import com.deuktemsiru.modules.catalog.adapter.out.persistence.ProductRepository
import com.deuktemsiru.modules.catalog.application.service.StoreService
import com.deuktemsiru.modules.catalog.domain.ProductStatus
import com.deuktemsiru.modules.catalog.domain.changeSaleStatus
import com.deuktemsiru.modules.identity.adapter.out.persistence.MemberRepository
import com.deuktemsiru.modules.order.api.OrderStatus
import com.deuktemsiru.modules.order.application.dto.CreateOrderRequest
import com.deuktemsiru.modules.order.application.dto.OrderItemRequest
import com.deuktemsiru.modules.order.application.dto.UpdateOrderStatusRequest
import com.deuktemsiru.modules.order.application.service.OrderService
import com.deuktemsiru.modules.store.adapter.out.persistence.StoreRepository
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DeuktemsiruApplicationTests {

    companion object {
        @Container
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:18.7")
    }

    @Autowired
    private lateinit var orderService: OrderService

    @Autowired
    private lateinit var storeService: StoreService

    @Autowired
    private lateinit var memberRepository: MemberRepository

    @Autowired
    private lateinit var storeRepository: StoreRepository

    @Autowired
    private lateinit var productRepository: ProductRepository

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun contextLoads() {
    }

    @Test
    fun `openapi json is publicly available and documents core api groups`() {
        mockMvc.perform(get("/docs"))
            .andExpect(status().isOk)
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl("/docs.html"))

        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.info.title").value("Deuktemsiru API"))
            .andExpect(content().string(containsString("/api/v1/auth/debug/login")))
            .andExpect(content().string(containsString("/api/v1/products")))
            .andExpect(content().string(containsString("/api/v1/cart")))
            .andExpect(content().string(containsString("Buyer Products")))
            .andExpect(content().string(containsString("Seller Orders")))
    }

    @Test
    fun `protected buyer api rejects requests without bearer token`() {
        mockMvc.perform(get("/api/v1/cart"))
            .andExpect { result ->
                assertTrue(
                    result.response.status == 401 || result.response.status == 403,
                    "Expected unauthenticated cart request to be rejected, got ${result.response.status}",
                )
            }
    }

    @Test
    fun `order creation rejects mixing products from different stores`() {
        val buyer = memberRepository.findByEmail("buyer@test.com").get()
        val stores = storeRepository.findAll()
        val firstStoreProduct = productRepository.findByStore(stores[0]).first()
        val otherStoreProduct = productRepository.findByStore(stores[1]).first()

        val error = assertThrows(IllegalArgumentException::class.java) {
            orderService.createOrder(
                buyer.memberId,
                CreateOrderRequest(
                    items = listOf(
                        OrderItemRequest(productId = firstStoreProduct.productId, quantity = 1),
                        OrderItemRequest(productId = otherStoreProduct.productId, quantity = 1),
                    ),
                ),
            )
        }

        assertEquals("같은 가게의 상품만 주문할 수 있습니다.", error.message)
    }

    @Test
    fun `order creation rejects invalid or excessive quantity without changing stock`() {
        val buyer = memberRepository.findByEmail("buyer@test.com").get()
        val store = storeRepository.findAll().first()
        val product = productRepository.findByStore(store).first()
        val originalStock = product.quantityRemaining

        assertThrows(IllegalArgumentException::class.java) {
            orderService.createOrder(
                buyer.memberId,
                CreateOrderRequest(
                    items = listOf(OrderItemRequest(productId = product.productId, quantity = 0)),
                ),
            )
        }

        assertThrows(IllegalArgumentException::class.java) {
            orderService.createOrder(
                buyer.memberId,
                CreateOrderRequest(
                    items = listOf(OrderItemRequest(productId = product.productId, quantity = originalStock + 1)),
                ),
            )
        }

        val reloaded = productRepository.findById(product.productId).get()
        assertEquals(originalStock, reloaded.quantityRemaining)
        assertEquals(ProductStatus.AVAILABLE, reloaded.status)
    }

    @Test
    fun `order creation decrements stock and marks sold out`() {
        val buyer = memberRepository.findByEmail("buyer@test.com").get()
        val store = storeRepository.findAll().first()
        val product = productRepository.findByStore(store).first()

        val order = orderService.createOrder(
            buyer.memberId,
            CreateOrderRequest(
                items = listOf(OrderItemRequest(productId = product.productId, quantity = product.quantityRemaining)),
            ),
        )

        val reloaded = productRepository.findById(product.productId).get()
        assertEquals(OrderStatus.PENDING, order.status)
        assertEquals(0, reloaded.quantityRemaining)
        assertEquals(ProductStatus.SOLD_OUT, reloaded.status)
    }

    @Test
    fun `order creation stores a pickup time inside every product window`() {
        val buyer = memberRepository.findByEmail("buyer@test.com").get()
        val product = productRepository.findByStore(storeRepository.findAll().first()).first()
        val pickupTime = product.pickupStart.toString()

        val created = orderService.createOrder(
            buyer.memberId,
            CreateOrderRequest(
                items = listOf(OrderItemRequest(product.productId, 1)),
                pickupTime = pickupTime,
            ),
        )

        assertEquals(pickupTime, created.pickupTime)
        assertEquals(pickupTime, orderService.getOrder(buyer.memberId, created.orderId).pickupTime)

        val error = assertThrows(IllegalArgumentException::class.java) {
            orderService.createOrder(
                buyer.memberId,
                CreateOrderRequest(
                    items = listOf(OrderItemRequest(product.productId, 1)),
                    pickupTime = product.pickupEnd.plusMinutes(1).toString(),
                ),
            )
        }
        assertEquals("선택한 픽업 시간이 상품의 픽업 가능 시간을 벗어났습니다.", error.message)
    }

    @Test
    fun `order cancellation restores stock and balance exactly once`() {
        val buyer = memberRepository.findByEmail("buyer@test.com").get()
        val product = productRepository.findByStore(storeRepository.findAll().first()).first()
        val originalStock = product.quantityRemaining
        val originalBalance = buyer.siruBalance
        val order = orderService.createOrder(
            buyer.memberId,
            CreateOrderRequest(items = listOf(OrderItemRequest(product.productId, 1))),
        )

        val cancelled = orderService.cancelOrder(buyer.memberId, order.orderId)

        assertEquals(OrderStatus.CANCELLED, cancelled.status)
        assertEquals(originalStock, productRepository.findById(product.productId).get().quantityRemaining)
        assertEquals(originalBalance, memberRepository.findById(buyer.memberId).get().siruBalance)
        assertThrows(IllegalArgumentException::class.java) {
            orderService.cancelOrder(buyer.memberId, order.orderId)
        }
    }

    @Test
    fun `manual pause preserves stock so seller can reopen sale`() {
        val store = storeRepository.findAll().first()
        val product = productRepository.findByStore(store).first()
        val originalStock = product.quantityRemaining

        product.changeSaleStatus(ProductStatus.PAUSED)
        assertEquals(ProductStatus.PAUSED, product.status)
        assertEquals(originalStock, product.quantityRemaining)

        product.changeSaleStatus(ProductStatus.AVAILABLE)
        assertEquals(ProductStatus.AVAILABLE, product.status)
        assertEquals(originalStock, product.quantityRemaining)
    }

    @Test
    fun `seller cannot manually mark product sold out without changing stock`() {
        val store = storeRepository.findAll().first()
        val product = productRepository.findByStore(store).first()
        val originalStock = product.quantityRemaining

        assertThrows(IllegalArgumentException::class.java) {
            product.changeSaleStatus(ProductStatus.SOLD_OUT)
        }

        assertEquals(ProductStatus.AVAILABLE, product.status)
        assertEquals(originalStock, product.quantityRemaining)
    }

    @Test
    fun `seller order status follows allowed transitions`() {
        val buyer = memberRepository.findByEmail("buyer@test.com").get()
        val seller = memberRepository.findByEmail("bakery@test.com").get()
        val store = storeRepository.findByOwner(seller).get()
        val product = productRepository.findByStore(store).first()
        val order = orderService.createOrder(
            buyer.memberId,
            CreateOrderRequest(
                items = listOf(OrderItemRequest(productId = product.productId, quantity = 1)),
            ),
        )

        assertThrows(IllegalArgumentException::class.java) {
            orderService.updateOrderStatus(seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.PICKED_UP))
        }

        assertEquals(
            OrderStatus.CONFIRMED,
            orderService.updateOrderStatus(seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.CONFIRMED)).status,
        )
        assertEquals(
            OrderStatus.PICKED_UP,
            orderService.updateOrderStatus(seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.PICKED_UP)).status,
        )

        assertThrows(IllegalArgumentException::class.java) {
            orderService.updateOrderStatus(seller.memberId, order.orderId, UpdateOrderStatusRequest(OrderStatus.CANCELLED))
        }
    }

    @Test
    fun `buyer can toggle wishlist`() {
        val buyer = memberRepository.findByEmail("buyer@test.com").get()
        val store = storeRepository.findAll().first()

        assertTrue(storeService.toggleWishlist(buyer.memberId, store.storeId))
        assertTrue(storeService.getWishlistBuyer(buyer.memberId).any { it.storeId == store.storeId })

        assertFalse(storeService.toggleWishlist(buyer.memberId, store.storeId))
        assertFalse(storeService.getWishlistBuyer(buyer.memberId).any { it.storeId == store.storeId })
    }
}
