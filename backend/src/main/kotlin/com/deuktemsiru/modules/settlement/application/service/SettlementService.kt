package com.deuktemsiru.modules.settlement.application.service

import com.deuktemsiru.common.nowDateTime
import com.deuktemsiru.common.orNotFound
import com.deuktemsiru.core.CommerceCore
import com.deuktemsiru.modules.order.api.OrderQueries
import com.deuktemsiru.modules.order.api.PaymentMethod
import com.deuktemsiru.modules.settlement.application.dto.SettlementItem
import com.deuktemsiru.modules.settlement.application.dto.SettlementListResponse
import com.deuktemsiru.modules.settlement.adapter.out.persistence.SettlementRepository
import com.deuktemsiru.modules.settlement.domain.Settlement
import com.deuktemsiru.modules.settlement.domain.SettlementStatus
import com.deuktemsiru.modules.store.domain.Store
import com.deuktemsiru.modules.store.api.Stores
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class SettlementService(
    private val settlementRepository: SettlementRepository,
    private val orders: OrderQueries,
    private val storeOwnershipService: Stores,
    private val clock: Clock,
) {

    fun getSettlements(sellerId: Long, year: Int, month: Int): SettlementListResponse {
        val store = storeOwnershipService.findSellerStoreOrNull(sellerId)
            ?: return SettlementListResponse(emptyList())

        val targetStart = LocalDate.of(year, month, 1)
        val targetEnd = targetStart.with(TemporalAdjusters.lastDayOfMonth())
        val now = LocalDate.now(clock)

        // DB에 저장된 정산 내역 중 해당 월에 겹치는 항목만 조회
        val saved = settlementRepository
            .findByStoreAndPeriodEndGreaterThanEqualAndPeriodStartLessThanEqualOrderByPeriodStartDesc(
                store,
                targetStart,
                targetEnd,
            )
            .map { SettlementItem.from(it) }

        // 요청 월이 현재 월이면 실시간 집계 항목을 상단에 추가
        val isCurrentMonth = year == now.year && month == now.monthValue
        val computedCurrentMonth = if (isCurrentMonth) currentMonthSettlement(store, targetStart, targetEnd) else null

        return SettlementListResponse((listOfNotNull(computedCurrentMonth) + saved))
    }

    @Transactional
    fun requestWithdrawal(sellerId: Long, year: Int, month: Int): SettlementItem {
        val store = storeOwnershipService.findSellerStore(sellerId)
        val start = LocalDate.of(year, month, 1)
        val end = start.with(TemporalAdjusters.lastDayOfMonth())
        val existing = settlementRepository.findFirstByStoreAndPeriodStartAndPeriodEndAndStatus(
            store,
            start,
            end,
            SettlementStatus.PENDING,
        )
        val settlement = existing ?: run {
            val computed = currentMonthSettlement(store, start, end)
                ?: throw IllegalStateException("출금 신청 가능한 정산 금액이 없습니다.")
            settlementRepository.save(
                Settlement(
                    store = store,
                    paymentMethod = PaymentMethod.SIRU,
                    periodStart = start,
                    periodEnd = end,
                    totalAmount = computed.totalSales,
                    feeAmount = computed.platformFee,
                    netAmount = computed.settlementAmount,
                )
            )
        }
        return SettlementItem.from(settlement)
    }

    private fun currentMonthSettlement(store: Store, start: LocalDate, end: LocalDate): SettlementItem? {
        val totalSales = Math.toIntExact(orders.pickedUpSales(
            store,
            start.atStartOfDay(),
            end.plusDays(1).atStartOfDay(),
        ))
        if (totalSales == 0) return null

        val fee = CommerceCore.settlementFee(totalSales)
        return SettlementItem(
            settlementId = 0,
            periodStart = start.toString(),
            periodEnd = end.toString(),
            totalSales = totalSales,
            platformFee = fee,
            settlementAmount = totalSales - fee,
            status = "PENDING",
            settledAt = null,
        )
    }

    /** 정산은 신청된 PENDING 건만 지급(COMPLETED)/반려(REJECTED)로 전이한다. 실제 송금은 수기로 처리한다. */
    @Transactional
    fun updateSettlementStatus(settlementId: Long, status: SettlementStatus): SettlementItem {
        require(status != SettlementStatus.PENDING) { "정산을 신청 대기 상태로 되돌릴 수 없습니다." }
        val settlement = settlementRepository.findById(settlementId).orNotFound("정산 내역을 찾을 수 없습니다.")
        check(settlement.status == SettlementStatus.PENDING) {
            "이미 처리된 정산입니다. (현재 ${settlement.status})"
        }
        settlement.status = status
        settlement.settledAt = if (status == SettlementStatus.COMPLETED) clock.nowDateTime() else null
        return SettlementItem.from(settlement)
    }
}
