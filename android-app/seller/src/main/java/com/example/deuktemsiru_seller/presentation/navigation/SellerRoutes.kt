package com.example.deuktemsiru_seller.presentation.navigation

object SellerRoute {
    const val LOGIN = "login"
    const val HOME = "home"
    const val ORDER = "order"
    const val SALES = "sales"
    const val PRODUCT = "product"
    const val MYPAGE = "mypage"
    const val NOTIFICATION = "notification"
    const val STORE = "store"
    const val PRODUCT_LISTING = "product_listing"
    const val MENU_REGISTRATION_PATTERN = "menu_registration?menuOnly={menuOnly}"
    const val PICKUP_VERIFY = "pickup_verify"
    const val ACCOUNT_INFO = "account_info"
    const val SETTLEMENT = "settlement"
    const val NOTIFICATION_SETTINGS = "notification_settings"

    val bottomNavRoutes = setOf(HOME, ORDER, SALES, PRODUCT, MYPAGE)

    fun menuRegistration(menuOnly: Boolean = false) = "menu_registration?menuOnly=$menuOnly"
}
