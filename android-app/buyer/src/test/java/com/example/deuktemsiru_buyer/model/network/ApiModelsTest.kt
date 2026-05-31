package com.example.deuktemsiru_buyer.model.network

import com.example.deuktemsiru_buyer.data.remote.*
import com.example.deuktemsiru_buyer.domain.model.*

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Test

class ApiModelsTest {

    private val gson = Gson()

    @Test
    fun `order request sends selected pickup time`() {
        val json = gson.toJsonTree(
            CreateOrderRequest(
                items = listOf(OrderItemRequest(productId = 1L, quantity = 1)),
                pickupTime = "18:30",
            )
        ).asJsonObject

        assertEquals("18:30", json["pickupTime"].asString)
    }

    @Test
    fun `serialized name aliases deserialize legacy field names`() {
        val toggle = gson.fromJson("""{"storeId":1,"wishlisted":true}""", WishlistToggleResponse::class.java)
        assertEquals(true, toggle.isWishlisted)
        val member = gson.fromJson(
            """{"memberId":1,"email":"a@b","nickname":"n","name":"n","role":"CONSUMER","status":1,"siruLinked":true,"createdAt":""}""",
            MemberApiResponse::class.java,
        )
        assertEquals(true, member.isSiruLinked)
    }

    @Test
    fun `member stats reads rewards returned by backend`() {
        val stats = gson.fromJson(
            """{"totalSavedAmount":12340,"totalCarbonSavedKg":3.5,"totalOrders":15,"grade":"TREE","points":1234,"couponCount":0}""",
            MemberStatsResponse::class.java,
        )

        assertEquals("TREE", stats.grade)
        assertEquals(1_234, stats.points)
        assertEquals(0, stats.couponCount)
    }
}
