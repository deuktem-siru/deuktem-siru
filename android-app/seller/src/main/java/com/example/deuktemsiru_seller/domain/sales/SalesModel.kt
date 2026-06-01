package com.example.deuktemsiru_seller.domain.sales

import com.deuktemsiru.core.CommerceCore
import com.example.deuktemsiru_seller.data.remote.ApiService
import com.example.deuktemsiru_seller.domain.model.SalesApiResponse
import com.example.deuktemsiru_seller.domain.model.SalesPeriod
import com.example.deuktemsiru_seller.domain.model.TopMenu
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class SalesModel(private val api: () -> ApiService, private val sellerId: () -> Long) {
    suspend fun load(period: SalesPeriod, offset: Int, today: LocalDate = LocalDate.now()): SalesSummary? {
        val target = today.offsetBy(period, offset)
        if (period != SalesPeriod.Day) {
            val sales = api().getSales(sellerId(), period.apiValue, target.toString()).data ?: return null
            return periodSummary(sales, offset)
        }
        val salesByDate = listOf(2L, 1L, 0L).map { daysAgo ->
            val date = target.minusDays(daysAgo)
            val sales = try {
                api().getSales(sellerId(), SalesPeriod.Day.apiValue, date.toString()).data
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (daysAgo == 0L) throw error
                null
            }
            date to sales
        }
        val entries = salesByDate.mapIndexed { index, (date, sales) ->
            val label = if (offset == 0) listOf("그제", "어제", "오늘")[index]
                else date.format(DateTimeFormatter.ofPattern("M/d"))
            SalesEntry(label, sales?.salesData?.sumOf { it.amount } ?: 0, index == 2)
        }
        val latest = salesByDate.last().second ?: return null
        return periodSummary(latest, offset).copy(entries = entries)
    }
}

data class SalesEntry(val label: String, val amount: Int, val highlighted: Boolean)

data class SalesSummary(
    val repeatPercent: Double?,
    val hourlyUnits: List<Long>,
    val total: Int,
    val orderCount: Int,
    val carbonSavedKg: Float,
    val topMenus: List<TopMenu>,
    val entries: List<SalesEntry>,
    val listedQuantity: Long?,
    val pickedUpQuantity: Long?,
) {
    val sellThrough: Double?
        get() = if (listedQuantity != null && listedQuantity > 0 && pickedUpQuantity != null)
            pickedUpQuantity * 100.0 / listedQuantity else null

    val estimatedFee = CommerceCore.settlementFee(total)

    fun extraProfit(cost: Long, avoidedCost: Long): Long =
        Math.addExact(total.toLong() - estimatedFee - cost, avoidedCost)
}

internal fun periodSummary(sales: SalesApiResponse, offset: Int) = SalesSummary(
    repeatPercent = sales.buyerCount?.takeIf { it > 0 }?.let { count ->
        sales.repeatBuyerCount?.times(100.0)?.div(count)
    },
    hourlyUnits = sales.hourlyUnits.orEmpty(),
    total = sales.salesData.sumOf { it.amount },
    orderCount = sales.todayOrderCount,
    listedQuantity = sales.listedQuantity,
    pickedUpQuantity = sales.pickedUpQuantity,
    carbonSavedKg = sales.carbonSavedKg ?: 0f,
    topMenus = sales.topMenus,
    entries = sales.salesData.mapIndexed { index, point ->
        SalesEntry(point.date, point.amount, offset == 0 && index == sales.salesData.lastIndex)
    },
)

fun LocalDate.offsetBy(period: SalesPeriod, offset: Int): LocalDate = when (period) {
    SalesPeriod.Day -> minusDays(offset.toLong())
    SalesPeriod.Month -> minusMonths(offset.toLong())
    SalesPeriod.Week -> minusWeeks(offset.toLong())
}

internal fun suggestedPrice(original: Int, floor: Int, minutes: Int, remaining: Int): Int? {
    if (floor !in 1 until original || minutes !in 1..180 || remaining <= 0) return null
    val rate = when {
        minutes <= 30 && remaining >= 3 -> 50
        minutes <= 60 && remaining >= 5 -> 40
        minutes <= 120 && remaining >= 8 -> 30
        else -> 20
    }
    return maxOf(floor, CommerceCore.discountPrice(original, rate))
}
