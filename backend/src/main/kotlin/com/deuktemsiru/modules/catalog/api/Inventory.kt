package com.deuktemsiru.modules.catalog.api

import com.deuktemsiru.modules.catalog.domain.Product
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.store.domain.Store
import java.time.LocalDate

data class ProductDeleting(val store: Store, val product: Product)

/** 호출한 트랜잭션에서만 유효한 상품 잠금. */
interface LockedProduct {
    val product: Product
    fun reserve(date: LocalDate, quantity: Int)
}

interface Inventory {
    fun listedQuantity(store: Store, start: LocalDate, endExclusive: LocalDate): Long
    fun lockProducts(productIds: List<Long>): Map<Long, LockedProduct>
    fun restore(quantities: List<Pair<Long, Int>>)
}

fun interface StoreAudience { fun followers(store: Store): List<Member> }
