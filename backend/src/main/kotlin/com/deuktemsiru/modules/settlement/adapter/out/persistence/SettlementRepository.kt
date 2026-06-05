package com.deuktemsiru.modules.settlement.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.settlement.domain.Settlement
import com.deuktemsiru.modules.store.domain.Store
import java.time.LocalDate

interface SettlementRepository : JpaRepository<Settlement, Long> {
    fun findByStoreAndPeriodEndGreaterThanEqualAndPeriodStartLessThanEqualOrderByPeriodStartDesc(
        store: Store,
        periodStart: LocalDate,
        periodEnd: LocalDate,
    ): List<Settlement>
    fun findFirstByStoreAndPeriodStartAndPeriodEndAndStatus(
        store: Store,
        periodStart: LocalDate,
        periodEnd: LocalDate,
        status: com.deuktemsiru.modules.settlement.domain.SettlementStatus,
    ): Settlement?
}
