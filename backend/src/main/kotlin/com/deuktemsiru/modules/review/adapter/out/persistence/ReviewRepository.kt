package com.deuktemsiru.modules.review.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.order.domain.Orders
import com.deuktemsiru.modules.review.domain.Review
import com.deuktemsiru.modules.store.domain.Store
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.Query

interface ReviewRepository : JpaRepository<Review, Long> {
    fun findByStoreAndIsDeletedFalseOrderByCreatedAtDesc(store: Store, pageable: Pageable): List<Review>
    fun existsByConsumerAndOrder(consumer: Member, order: Orders): Boolean

    @Query(
        """
        SELECT COUNT(r) as reviewCount, AVG(r.rating) as ratingAvg
        FROM Review r
        WHERE r.store = :store AND r.isDeleted = false
        """
    )
    fun summarizeRatingByStore(store: Store): ReviewRatingSummary
}

interface ReviewRatingSummary {
    val reviewCount: Long
    val ratingAvg: Double?
}
