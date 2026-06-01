package com.deuktemsiru.modules.catalog.application.service

import com.deuktemsiru.common.orNotFound
import com.deuktemsiru.modules.catalog.api.Inventory
import com.deuktemsiru.modules.catalog.api.LockedProduct
import com.deuktemsiru.modules.catalog.api.StoreAudience
import com.deuktemsiru.modules.catalog.adapter.out.persistence.ProductRepository
import com.deuktemsiru.modules.catalog.adapter.out.persistence.WishlistRepository
import com.deuktemsiru.modules.catalog.domain.Product
import com.deuktemsiru.modules.catalog.domain.ProductStatus
import com.deuktemsiru.modules.store.api.AvailableProducts
import com.deuktemsiru.modules.store.domain.Store
import java.time.LocalDate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(propagation = Propagation.MANDATORY)
class InventoryService(
    private val products: ProductRepository,
    private val wishlists: WishlistRepository,
) : Inventory, AvailableProducts, StoreAudience {
    override fun listedQuantity(store: Store, start: LocalDate, endExclusive: LocalDate) =
        products.listedQuantity(store, start, endExclusive)

    override fun availableCount(store: Store, date: LocalDate) =
        products.countByStoreAndAvailableDateAndStatus(store, date, ProductStatus.AVAILABLE)

    override fun followers(store: Store) = wishlists.findByStore(store).map { it.member }

    // 서로 다른 순서로 들어온 주문도 동일한 순서로 잠근다.
    override fun lockProducts(productIds: List<Long>): Map<Long, LockedProduct> = lockStock(productIds)

    private fun lockStock(productIds: List<Long>) =
        productIds.distinct().sorted().associateWith {
            Stock(products.findByIdForUpdate(it).orNotFound("상품을 찾을 수 없습니다."))
        }

    private class Stock(override val product: Product) : LockedProduct {
        override fun reserve(date: LocalDate, quantity: Int) {
            require(quantity > 0) { "주문 수량은 1개 이상이어야 합니다." }
            product.requirePurchasableOn(date, quantity)
            product.quantityRemaining -= quantity
            if (product.quantityRemaining == 0) product.status = ProductStatus.SOLD_OUT
        }
    }

    override fun restore(quantities: List<Pair<Long, Int>>) {
        val locked = lockStock(quantities.map { it.first })
        quantities.forEach { (id, quantity) ->
            val product = locked.getValue(id).product
            product.quantityRemaining += quantity
            if (product.status == ProductStatus.SOLD_OUT) product.status = ProductStatus.AVAILABLE
        }
    }
}
