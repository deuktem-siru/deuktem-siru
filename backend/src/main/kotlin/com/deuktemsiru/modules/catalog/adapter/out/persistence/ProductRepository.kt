package com.deuktemsiru.modules.catalog.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.catalog.domain.Product
import com.deuktemsiru.modules.catalog.domain.ProductStatus
import com.deuktemsiru.modules.store.domain.Store
import jakarta.persistence.LockModeType
import java.time.LocalDate
import java.util.Optional
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ProductRepository : JpaRepository<Product, Long> {
    @Query("select coalesce(sum(p.quantityTotal), 0) from Product p where p.store = :store and p.availableDate >= :start and p.availableDate < :endExclusive")
    fun listedQuantity(@Param("store") store: Store, @Param("start") start: LocalDate, @Param("endExclusive") endExclusive: LocalDate): Long

    fun findByStore(store: Store): List<Product>
    fun findByStoreAndAvailableDateOrderByCreatedAtDesc(store: Store, date: LocalDate): List<Product>
    fun findByStoreInAndAvailableDateAndStatusAndQuantityRemainingGreaterThan(
        stores: List<Store>,
        date: LocalDate,
        status: ProductStatus,
        quantityRemaining: Int,
    ): List<Product>
    fun findByStoreAndAvailableDateAndStatusAndQuantityRemainingGreaterThan(
        store: Store,
        date: LocalDate,
        status: ProductStatus,
        quantityRemaining: Int,
    ): List<Product>
    fun findByStoreInAndAvailableDateAndStatus(stores: List<Store>, date: LocalDate, status: ProductStatus): List<Product>
    fun findByStoreAndAvailableDateAndStatus(store: Store, date: LocalDate, status: ProductStatus): List<Product>
    fun countByStoreAndAvailableDateAndStatus(store: Store, date: LocalDate, status: ProductStatus): Int

    @Query(
        """
        select p.store.storeId as storeId, coalesce(sum(p.quantityRemaining), 0) as productCount
        from Product p
        where p.store.storeId in :storeIds
          and p.availableDate = :date
          and p.status = :status
        group by p.store.storeId
        """
    )
    fun countAvailableProductsByStoreIds(
        @Param("storeIds") storeIds: List<Long>,
        @Param("date") date: LocalDate,
        @Param("status") status: ProductStatus,
    ): List<StoreProductCount>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.productId = :id")
    fun findByIdForUpdate(@Param("id") id: Long): Optional<Product>
}

interface StoreProductCount {
    val storeId: Long
    val productCount: Long
}
