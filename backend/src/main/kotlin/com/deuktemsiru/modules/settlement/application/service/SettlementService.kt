package com.deuktemsiru.modules.settlement.application.service

import com.deuktemsiru.common.nowDateTime
import com.deuktemsiru.modules.identity.api.Members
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
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class SettlementService(
    private val settlementRepository: SettlementRepository,
    private val members: Members,
    private val orders: OrderQueries,
    private val storeOwnershipService: Stores,
    private val clock: Clock,
) {

    fun getSettlements(sellerId: Long, year: Int, month: Int): SettlementListResponse {
        val store = storeOwnershipService.findSellerStoreOrNull(sellerId)
            ?: return SettlementListResponse(emptyList())

        val targetStart = LocalDate.of(year, month, 1)
        val targetEnd = targetStart.with(TemporalAdjusters.lastDayOfMonth())
        val saved = history(store, targetStart, targetEnd)
        val available = availableSettlement(store, targetStart, targetEnd, saved)
        return SettlementListResponse(listOfNotNull(available) + saved.map { SettlementItem.from(it) })
    }

    private fun history(store: Store, start: LocalDate, end: LocalDate) =
        settlementRepository.findByStoreAndPeriodStartAndPeriodEndOrderBySettlementIdDesc(store, start, end)

    @Transactional
    fun requestWithdrawal(sellerId: Long, year: Int, month: Int): SettlementItem {
        // 첫 신청에는 잠글 정산 행이 없으므로 판매자별로 직렬화한다.
        members.findMemberForUpdate(sellerId)
        val store = storeOwnershipService.findSellerStore(sellerId)
        val start = LocalDate.of(year, month, 1)
        val end = start.with(TemporalAdjusters.lastDayOfMonth())
        val saved = history(store, start, end)
        val existing = saved.firstOrNull { it.status == SettlementStatus.PENDING }
        val settlement = existing ?: run {
            val computed = availableSettlement(store, start, end, saved)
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

    private fun availableSettlement(
        store: Store, start: LocalDate, end: LocalDate, saved: List<Settlement>,
    ): SettlementItem? {
        if (saved.any { it.status == SettlementStatus.PENDING }) return null
        val paid = saved.filter { it.status == SettlementStatus.COMPLETED }
        val totalSales = Math.toIntExact(orders.pickedUpSales(
            store,
            start.atStartOfDay(),
            end.plusDays(1).atStartOfDay(),
        ))
        val remaining = totalSales - paid.sumOf { it.totalAmount.toLong() }
        if (remaining <= 0) return null

        val fee = CommerceCore.settlementFee(totalSales) - paid.sumOf { it.feeAmount }
        val net = remaining.toInt() - fee
        if (net <= 0) return null
        return SettlementItem(
            settlementId = 0,
            periodStart = start.toString(),
            periodEnd = end.toString(),
            totalSales = remaining.toInt(),
            platformFee = fee,
            settlementAmount = net,
            status = "PENDING",
            settledAt = null,
        )
    }

    /** 정산은 신청된 PENDING 건만 지급(COMPLETED)/반려(REJECTED)로 전이한다. 실제 송금은 수기로 처리한다. */
    @Transactional
    fun updateSettlementStatus(settlementId: Long, status: SettlementStatus): SettlementItem {
        require(status != SettlementStatus.PENDING) { "정산을 신청 대기 상태로 되돌릴 수 없습니다." }
        val settlement = settlementRepository.findOneBySettlementId(settlementId)
            ?: throw NoSuchElementException("정산 내역을 찾을 수 없습니다.")
        check(settlement.status == SettlementStatus.PENDING) {
            "이미 처리된 정산입니다. (현재 ${settlement.status})"
        }
        settlement.status = status
        settlement.settledAt = if (status == SettlementStatus.COMPLETED) {
            clock.nowDateTime().truncatedTo(ChronoUnit.MICROS)
        } else null
        return SettlementItem.from(settlement)
    }
}
