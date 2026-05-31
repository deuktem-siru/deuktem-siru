package com.deuktemsiru.modules.settlement.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.settlement.domain.Settlement
import com.deuktemsiru.modules.store.domain.Store
import java.time.LocalDate

interface SettlementRepository : JpaRepository<Settlement, Long> {
    fun findByStoreAndPeriodStartAndPeriodEndOrderBySettlementIdDesc(
        store: Store,
        periodStart: LocalDate,
        periodEnd: LocalDate,
    ): List<Settlement>

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    fun findOneBySettlementId(settlementId: Long): Settlement?
}
