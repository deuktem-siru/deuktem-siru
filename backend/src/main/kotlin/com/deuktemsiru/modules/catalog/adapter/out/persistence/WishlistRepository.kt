package com.deuktemsiru.modules.catalog.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.catalog.domain.Wishlist
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.store.domain.Store
import java.util.Optional

interface WishlistRepository : JpaRepository<Wishlist, Long> {
    fun findByMember(member: Member): List<Wishlist>
    fun findByStore(store: Store): List<Wishlist>
    fun findByMemberAndStoreIn(member: Member, stores: List<Store>): List<Wishlist>
    fun findByMemberAndStore(member: Member, store: Store): Optional<Wishlist>
    fun existsByMemberAndStore(member: Member, store: Store): Boolean
    fun countByStore(store: Store): Long
}
