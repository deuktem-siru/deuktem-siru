package com.example.deuktemsiru_seller.model.sales

import com.example.deuktemsiru_seller.domain.sales.*

import com.example.deuktemsiru_seller.domain.model.DailySales
import com.example.deuktemsiru_seller.domain.model.SalesApiResponse
import com.example.deuktemsiru_seller.domain.model.SalesPeriod
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class SalesModelTest {
    @Test fun closingPriceAndRepeatCustomers() {
        assertEquals(5500, suggestedPrice(10000, 5500, 30, 3))
        assertEquals(8000, suggestedPrice(10000, 1, 30, 1))
        assertNull(suggestedPrice(10000, 1, 0, 3))
        assertEquals(50.0, periodSummary(SalesApiResponse(buyerCount = 2, repeatBuyerCount = 1), 0).repeatPercent!!, 0.01)
    }

    @Test fun `daily totals include sales after midnight's first bucket`() = kotlinx.coroutines.runBlocking {
        val response = com.example.deuktemsiru_seller.domain.model.ApiResponse(200, "OK",
            SalesApiResponse(listedQuantity = 8L, pickedUpQuantity = 2L, todaySales = 7900, todayOrderCount = 1,
                salesData = listOf(DailySales("0시", 0), DailySales("22시", 7900))))
        val api = java.lang.reflect.Proxy.newProxyInstance(
            javaClass.classLoader,
            arrayOf(com.example.deuktemsiru_seller.data.remote.ApiService::class.java),
        ) { _, method, _ ->
            check(method.name == "getSales")
            response
        } as com.example.deuktemsiru_seller.data.remote.ApiService
        val summary = SalesModel({ api }) { 5L }.load(SalesPeriod.Day, 0, LocalDate.of(2026, 11, 11))!!
        assertEquals(7900, summary.total)
        assertEquals(25.0, summary.sellThrough!!, 0.0)
        assertEquals(7563L, summary.extraProfit(300, 200))
        assertNull(periodSummary(SalesApiResponse(listedQuantity = 0, pickedUpQuantity = 0), 0).sellThrough)
        assertEquals(listOf(7900, 7900, 7900), summary.entries.map { it.amount })
    }

    @Test fun `summary totals all chart points and highlights only the current period`() {
        val response = SalesApiResponse(todayOrderCount = 3,
            salesData = listOf(DailySales("월", 1000), DailySales("화", 2000)))
        val current = periodSummary(response, 0)
        assertEquals(3000, current.total)
        assertEquals(3, current.orderCount)
        assertEquals(0f, current.carbonSavedKg, 0f)
        assertEquals(listOf(false, true), current.entries.map { it.highlighted })
        assertTrue(periodSummary(response, 1).entries.none { it.highlighted })
        assertEquals(0, periodSummary(SalesApiResponse(), 0).total)
    }

    @Test fun `period offsets handle month and year boundaries`() {
        val date = LocalDate.of(2026, 1, 31)
        assertEquals(LocalDate.of(2025, 12, 31), date.offsetBy(SalesPeriod.Month, 1))
        assertEquals(LocalDate.of(2026, 1, 24), date.offsetBy(SalesPeriod.Week, 1))
        assertEquals(LocalDate.of(2026, 1, 30), date.offsetBy(SalesPeriod.Day, 1))
    }
}
