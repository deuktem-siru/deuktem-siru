package com.example.deuktemsiru_seller.model.network

import com.example.deuktemsiru_seller.data.remote.wireGson
import com.example.deuktemsiru_seller.domain.model.SaleItemCreateRequest
import com.example.deuktemsiru_seller.domain.product.discountPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SaleItemRequestTest {
    @Test
    fun directPriceOmitsRateAndPercentagePricePreservesBothFields() {
        val gson = wireGson()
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
}
