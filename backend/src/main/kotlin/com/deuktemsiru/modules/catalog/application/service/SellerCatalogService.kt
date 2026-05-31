package com.deuktemsiru.modules.catalog.application.service

import com.deuktemsiru.common.orNotFound
import com.deuktemsiru.common.storage.MenuImageStorageService
import org.springframework.web.multipart.MultipartFile
import com.deuktemsiru.common.toLocalDateOrThrow
import com.deuktemsiru.common.toLocalTimeOrThrow
import com.deuktemsiru.common.today
import com.deuktemsiru.core.CommerceCore
import com.deuktemsiru.modules.catalog.api.ProductDeleting
import com.deuktemsiru.modules.catalog.application.dto.SaleItemRequest
import com.deuktemsiru.modules.catalog.application.dto.SellerMenuItemRequest
import com.deuktemsiru.modules.catalog.application.dto.SellerMenuItemResponse
import com.deuktemsiru.modules.catalog.application.dto.SellerMenuItemUpdateRequest
import com.deuktemsiru.modules.catalog.application.dto.SellerSaleItemResponse
import com.deuktemsiru.modules.catalog.application.dto.UpdateSaleItemRequest
import com.deuktemsiru.modules.catalog.application.dto.UpdateSaleStatusRequest
import com.deuktemsiru.modules.catalog.application.dto.toProductStatus
import com.deuktemsiru.modules.catalog.adapter.out.persistence.MenuItemRepository
import com.deuktemsiru.modules.catalog.adapter.out.persistence.ProductRepository
import com.deuktemsiru.modules.catalog.domain.MenuItem
import com.deuktemsiru.modules.catalog.domain.Product
import com.deuktemsiru.modules.catalog.domain.ProductImage
import com.deuktemsiru.modules.catalog.domain.ProductStatus
import com.deuktemsiru.modules.catalog.domain.changeSaleStatus
import com.deuktemsiru.modules.catalog.domain.discountRate
import com.deuktemsiru.modules.store.domain.Store
import com.deuktemsiru.modules.store.api.Stores
import java.time.Clock
import java.time.LocalDate
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class SellerCatalogService(
    private val menuItemRepository: MenuItemRepository,
    private val productRepository: ProductRepository,
    private val menuImageStorageService: MenuImageStorageService,
    private val storeOwnershipService: Stores,
    private val events: ApplicationEventPublisher,
    private val clock: Clock,
) {
    // ── 상품 관리 ─────────────────────────────────────────────────────────────

    fun getProducts(sellerId: Long, date: LocalDate? = null, status: String? = null): List<SellerSaleItemResponse> {
        val store = storeOwnershipService.findSellerStoreOrNull(sellerId) ?: return emptyList()
        val targetDate = date ?: today()
        val products = if (status != null) {
            val statusEnum = status.toProductStatus()
            productRepository.findByStoreAndAvailableDateAndStatus(store, targetDate, statusEnum)
        } else {
            productRepository.findByStoreAndAvailableDateOrderByCreatedAtDesc(store, targetDate)
                .filter { it.status != ProductStatus.DELETED }
        }
        return products.map { SellerSaleItemResponse.from(it) }
    }

    @Transactional
    fun createProduct(
        sellerId: Long,
        req: SaleItemRequest,
        images: List<MultipartFile> = emptyList(),
    ): SellerSaleItemResponse {
        require(req.name.isNotBlank()) { "상품 이름을 입력해 주세요." }
        require(req.quantityTotal > 0) { "판매 수량은 1개 이상이어야 합니다." }
        validatePrice(req.originalPrice, req.discountPrice)
        req.discountRate?.let { rate ->
            require(rate in 1..99 && CommerceCore.discountPrice(req.originalPrice, rate) == req.discountPrice) {
                "할인율과 할인가가 일치하지 않습니다."
            }
        }

        val store = storeOwnershipService.findSellerStore(sellerId)
        require(store.isVerified) { "매장 승인 후에 상품을 등록할 수 있습니다." }
        val menuItem = req.menuItemId?.let { findSellerMenu(store, it) }

        val pickupStart = req.pickupStart.toLocalTimeOrThrow("픽업 시작 시간")
        val pickupEnd = req.pickupEnd.toLocalTimeOrThrow("픽업 종료 시간")
        require(CommerceCore.validPickupWindow(pickupStart, pickupEnd)) { "픽업 종료 시간은 시작 시간보다 늦어야 합니다." }

        val product = productRepository.save(
            Product(
                store = store,
                menuItem = menuItem,
                name = req.name,
                description = menuItem?.description,
                thumbnailUrl = menuItem?.imageUrl,
                originalPrice = req.originalPrice,
                discountPrice = req.discountPrice,
                quantityTotal = req.quantityTotal,
                quantityRemaining = req.quantityTotal,
                allergenInfo = req.allergenInfo ?: menuItem?.allergenInfo,
                madeAt = req.madeAt,
                pickupStart = pickupStart,
                pickupEnd = pickupEnd,
                availableDate = req.availableDate.toLocalDateOrThrow("판매일"),
            )
        )
        product.addImages(images)
        return SellerSaleItemResponse.from(product)
    }

    @Transactional
    fun updateProductStatus(sellerId: Long, productId: Long, req: UpdateSaleStatusRequest): SellerSaleItemResponse {
        val store = storeOwnershipService.findSellerStore(sellerId)
        val product = findSellerProduct(store, productId)
        product.changeSaleStatus(req.status.toProductStatus())
        return SellerSaleItemResponse.from(product)
    }

    @Transactional
    fun updateProduct(sellerId: Long, productId: Long, req: UpdateSaleItemRequest): SellerSaleItemResponse {
        val store = storeOwnershipService.findSellerStore(sellerId)
        val product = findSellerProduct(store, productId)
        require(product.status != ProductStatus.DELETED) { "삭제된 상품은 수정할 수 없습니다." }

        val nextOriginalPrice = req.originalPrice ?: product.originalPrice
        val nextDiscountPrice = req.discountPrice ?: product.discountPrice
        validatePrice(nextOriginalPrice, nextDiscountPrice)
        product.originalPrice = nextOriginalPrice
        product.discountPrice = nextDiscountPrice

        req.quantityRemaining?.let {
            require(it >= 0) { "잔여 수량은 0개 이상이어야 합니다." }
            require(it <= product.quantityTotal) { "잔여 수량은 총 수량보다 많을 수 없습니다." }
            product.quantityRemaining = it
            product.status = when {
                it == 0 -> ProductStatus.SOLD_OUT
                product.status == ProductStatus.SOLD_OUT -> ProductStatus.AVAILABLE
                else -> product.status
            }
        }
        return SellerSaleItemResponse.from(product)
    }

    @Transactional
    fun deleteProduct(sellerId: Long, productId: Long) {
        val store = storeOwnershipService.findSellerStore(sellerId)
        val product = findSellerProduct(store, productId)
        events.publishEvent(ProductDeleting(store, product))
        product.status = ProductStatus.DELETED
    }

    // ── 메뉴 마스터 관리 ──────────────────────────────────────────────────────

    fun getMenus(sellerId: Long): List<SellerMenuItemResponse> {
        val store = storeOwnershipService.findSellerStoreOrNull(sellerId) ?: return emptyList()
        return menuItemRepository.findByStoreAndIsActiveTrue(store).map { SellerMenuItemResponse.from(it) }
    }

    @Transactional
    fun createMenu(sellerId: Long, req: SellerMenuItemRequest, imageUrl: String? = null): SellerMenuItemResponse {
        require(req.name.isNotBlank()) { "메뉴 이름을 입력해 주세요." }
        require(req.originalPrice > 0) { "정상가는 1원 이상이어야 합니다." }
        val menuItem = menuItemRepository.save(
            MenuItem(
                store = storeOwnershipService.findSellerStore(sellerId),
                name = req.name,
                description = req.description,
                originalPrice = req.originalPrice,
                imageUrl = imageUrl,
                allergenInfo = req.allergenInfo,
            )
        )
        return SellerMenuItemResponse.from(menuItem)
    }

    @Transactional
    fun createMenuWithImage(
        sellerId: Long,
        req: SellerMenuItemRequest,
        image: MultipartFile?,
    ): SellerMenuItemResponse {
        return createMenu(sellerId, req, menuImageStorageService.save(image))
    }

    @Transactional
    fun updateMenu(sellerId: Long, menuItemId: Long, req: SellerMenuItemUpdateRequest): SellerMenuItemResponse {
        val store = storeOwnershipService.findSellerStore(sellerId)
        val menuItem = findSellerMenu(store, menuItemId)
        req.name?.takeIf { it.isNotBlank() }?.let { menuItem.name = it }
        req.originalPrice?.let {
            require(it > 0) { "정상가는 1원 이상이어야 합니다." }
            menuItem.originalPrice = it
        }
        return SellerMenuItemResponse.from(menuItem)
    }

    @Transactional
    fun deleteMenu(sellerId: Long, menuItemId: Long) {
        val store = storeOwnershipService.findSellerStore(sellerId)
        val menuItem = findSellerMenu(store, menuItemId)
        menuItem.isActive = false
    }

    private fun findSellerProduct(store: Store, productId: Long): Product =
        productRepository.findById(productId).orNotFound("판매 상품을 찾을 수 없습니다.")
            .also { require(it.store.storeId == store.storeId) { "접근 권한이 없습니다." } }

    private fun findSellerMenu(store: Store, menuItemId: Long): MenuItem =
        menuItemRepository.findById(menuItemId).orNotFound("메뉴를 찾을 수 없습니다.")
            .also { require(it.store.storeId == store.storeId) { "접근 권한이 없습니다." } }

    private fun Product.addImages(images: List<MultipartFile>) {
        images.mapNotNull { menuImageStorageService.save(it) }.forEachIndexed { index, imageUrl ->
            this.images += ProductImage(product = this, imageUrl = imageUrl, displayOrder = index)
        }
        thumbnailUrl = this.images.minByOrNull { it.displayOrder }?.imageUrl ?: thumbnailUrl
    }

    private fun validatePrice(originalPrice: Int, discountPrice: Int) {
        require(originalPrice > 0) { "정상가는 1원 이상이어야 합니다." }
        require(discountPrice > 0) { "할인가는 1원 이상이어야 합니다." }
        require(CommerceCore.validPrice(originalPrice, discountPrice)) { "할인가는 정가보다 낮아야 합니다." }
    }

    private fun today() = clock.today()
}
