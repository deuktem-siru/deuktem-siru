package com.deuktemsiru.modules.catalog.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.catalog.domain.MenuItem
import com.deuktemsiru.modules.store.domain.Store

interface MenuItemRepository : JpaRepository<MenuItem, Long> {
    fun findByStore(store: Store): List<MenuItem>
    fun findByStoreAndIsActiveTrue(store: Store): List<MenuItem>
}
