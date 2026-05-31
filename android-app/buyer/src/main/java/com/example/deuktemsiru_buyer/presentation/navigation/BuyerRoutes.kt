package com.example.deuktemsiru_buyer.presentation.navigation

import android.net.Uri

object BuyerRoute {
    const val ONBOARDING = "onboarding"
    const val TERMS = "terms"
    const val SIRU_LINK_PATTERN =
        "siru_link?returnToPayment={returnToPayment}&storeId={storeId}&menuId={menuId}&totalPrice={totalPrice}&fromCart={fromCart}&pickupTime={pickupTime}"
    const val HOME = "home"
    const val MAP = "map"
    const val WISHLIST = "wishlist"
    const val ORDERS = "orders"
    const val MYPAGE = "mypage"
    const val STORE_DETAIL_PATTERN = "store_detail/{storeId}"
    const val CART = "cart"
    const val PAYMENT_PATTERN =
        "payment?storeId={storeId}&menuId={menuId}&totalPrice={totalPrice}&fromCart={fromCart}&pickupTime={pickupTime}&autoPayAfterLink={autoPayAfterLink}"
    const val PICKUP_PATTERN = "pickup/{storeId}"
    const val ROUTE_MAP_PATTERN = "route_map?destLat={destLat}&destLng={destLng}&destName={destName}"

    val bottomNavRoutes = setOf(HOME, MAP, WISHLIST, ORDERS, MYPAGE)

    fun storeDetail(storeId: Long) = "store_detail/$storeId"

    fun payment(
        storeId: Long,
        menuId: Long = 0L,
        totalPrice: Int = 0,
        fromCart: Boolean = false,
        pickupTime: String? = null,
        autoPayAfterLink: Boolean = false,
    ): String {
        val encodedPickup = Uri.encode(pickupTime.orEmpty())
        return "payment?storeId=$storeId&menuId=$menuId&totalPrice=$totalPrice&fromCart=$fromCart&pickupTime=$encodedPickup&autoPayAfterLink=$autoPayAfterLink"
    }

    fun siruLink(
        returnToPayment: Boolean = false,
        storeId: Long = 0L,
        menuId: Long = 0L,
        totalPrice: Int = 0,
        fromCart: Boolean = false,
        pickupTime: String? = null,
    ): String {
        val encodedPickup = Uri.encode(pickupTime.orEmpty())
        return "siru_link?returnToPayment=$returnToPayment&storeId=$storeId&menuId=$menuId&totalPrice=$totalPrice&fromCart=$fromCart&pickupTime=$encodedPickup"
    }

    fun pickup(storeId: Long) = "pickup/$storeId"

    fun routeMap(destLat: Double, destLng: Double, destName: String): String =
        "route_map?destLat=$destLat&destLng=$destLng&destName=${Uri.encode(destName)}"
}
