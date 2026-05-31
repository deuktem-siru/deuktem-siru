package com.deuktemsiru.modules.store.api

import com.deuktemsiru.modules.store.domain.Store
import java.time.LocalDate

interface Stores {
    fun count(): Long
    fun findStore(storeId: Long): Store
    fun findSellerStore(sellerId: Long): Store
    fun findSellerStoreOrNull(sellerId: Long): Store?
    fun visibleStores(category: String?): List<Store>
    fun updateRating(storeId: Long, reviewCount: Int, average: Double)
}

fun interface PendingOrders { fun pendingCount(store: Store): Int }
fun interface AvailableProducts { fun availableCount(store: Store, date: LocalDate): Int }
