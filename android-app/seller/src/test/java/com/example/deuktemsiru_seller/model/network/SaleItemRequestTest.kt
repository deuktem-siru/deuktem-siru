package com.example.deuktemsiru_seller.model.network

import com.example.deuktemsiru_seller.domain.model.SaleItemApiResponse
import com.example.deuktemsiru_seller.domain.model.SaleItemCreateRequest
import com.example.deuktemsiru_seller.domain.model.SalesApiResponse
import com.example.deuktemsiru_seller.domain.product.discountPrice
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SaleItemRequestTest {
    @Test
    fun directPriceOmitsRateAndPercentagePricePreservesBothFields() {
        val gson = Gson()
        val direct = SaleItemCreateRequest(
            name = "빵", originalPrice = 1001, discountPrice = 601, quantityTotal = 1,
            pickupStart = "18:00", pickupEnd = "19:00", availableDate = "2026-12-20",
        )
        assertFalse(gson.toJsonTree(direct).asJsonObject.has("discountRate"))
        val priced = direct.copy(discountRate = 40, discountPrice = discountPrice(direct.originalPrice, 40))
        val json = gson.toJsonTree(priced).asJsonObject
        assertEquals(40, json["discountRate"].asInt)
        assertEquals(600, json["discountPrice"].asInt)
    }

    @Test
    fun serializedNameMapsServerWireFields() {
        val gson = Gson()
        val item = gson.fromJson(
            """{"productId":7,"name":"빵","originalPrice":1000,"discountPrice":500,"quantityRemaining":2,"quantityTotal":5,"status":"AVAILABLE"}""",
            SaleItemApiResponse::class.java,
        )
        assertEquals(7L, item.id)
        assertEquals(500, item.discountedPrice)
        assertEquals(2, item.remainingItems)
        assertEquals(5, item.totalItems)
        val sales = gson.fromJson(
            """{"totalAmount":9000,"totalOrders":3,"topProducts":[{"productName":"빵","soldCount":2}]}""",
            SalesApiResponse::class.java,
        )
        assertEquals(9000, sales.todaySales)
        assertEquals(3, sales.todayOrderCount)
        assertEquals("빵", sales.topMenus.single().name)
        assertEquals(2, sales.topMenus.single().count)
    }
}
