package com.deuktemsiru.modules.store.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.store.domain.CategoryType
import com.deuktemsiru.modules.store.domain.Store
import java.util.Optional
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface StoreRepository : JpaRepository<Store, Long> {
    fun findByOwner(owner: Member): Optional<Store>
    fun existsByOwner(owner: Member): Boolean

    @Query("SELECT DISTINCT s FROM Store s JOIN s.categories c WHERE c.category = :category")
    fun findByCategory(@Param("category") category: CategoryType): List<Store>
}
