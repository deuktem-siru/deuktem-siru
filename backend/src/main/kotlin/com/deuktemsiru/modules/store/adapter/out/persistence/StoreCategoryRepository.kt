package com.deuktemsiru.modules.store.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.store.domain.CategoryType
import com.deuktemsiru.modules.store.domain.Store
import com.deuktemsiru.modules.store.domain.StoreCategory

interface StoreCategoryRepository : JpaRepository<StoreCategory, Long> {
    fun findByStore(store: Store): List<StoreCategory>
    fun findByCategory(category: CategoryType): List<StoreCategory>
}
