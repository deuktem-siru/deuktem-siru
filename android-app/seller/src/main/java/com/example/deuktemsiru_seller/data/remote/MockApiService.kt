package com.example.deuktemsiru_seller.data.remote

import com.deuktemsiru.core.CommerceCore
import com.example.deuktemsiru_seller.domain.model.*

import okhttp3.MultipartBody
import okhttp3.RequestBody

object MockApiService : ApiService {

    private var _store = StoreApiResponse(
        id = 1L,
        name = "남산 베이커리",
        category = "BAKERY",
        address = "서울시 용산구 남산동 2가 123-4",
        phone = "02-1234-5678",
        closingTime = "21:00",
    )

    private val menus = mutableListOf(
        MenuItemApiResponse(id = 1L, name = "크루아상", emoji = "🥐", originalPrice = 3800),
        MenuItemApiResponse(id = 2L, name = "소금빵", emoji = "🍞", originalPrice = 2500),
        MenuItemApiResponse(id = 3L, name = "바게트", emoji = "🥖", originalPrice = 4500),
        MenuItemApiResponse(id = 4L, name = "시나몬롤", emoji = "🌀", originalPrice = 3200),
        MenuItemApiResponse(id = 5L, name = "스콘", emoji = "🧁", originalPrice = 2800),
    )

    private val saleItems = mutableListOf(
        SaleItemApiResponse(
            id = 1L, menuItemId = 1L, name = "크루아상", emoji = "🥐",
            originalPrice = 3800, discountedPrice = 2660, discountRate = 30,
            remainingItems = 3, totalItems = 5, status = SaleStatus.Available.apiValue, pickupTimeSlot = "19:00~20:00",
        ),
        SaleItemApiResponse(
            id = 2L, menuItemId = 2L, name = "소금빵", emoji = "🍞",
            originalPrice = 2500, discountedPrice = 2000, discountRate = 20,
            remainingItems = 5, totalItems = 8, status = SaleStatus.Available.apiValue, pickupTimeSlot = "19:30~20:30",
        ),
        SaleItemApiResponse(
            id = 3L, menuItemId = 3L, name = "바게트", emoji = "🥖",
            originalPrice = 4500, discountedPrice = 3375, discountRate = 25,
            remainingItems = 0, totalItems = 3, status = SaleStatus.SoldOut.apiValue, pickupTimeSlot = "18:00~19:00",
        ),
        SaleItemApiResponse(
            id = 4L, menuItemId = 4L, name = "시나몬롤", emoji = "🌀",
            originalPrice = 3200, discountedPrice = 2240, discountRate = 30,
            remainingItems = 2, totalItems = 4, status = SaleStatus.Available.apiValue, pickupTimeSlot = "20:00~21:00",
        ),
    )

    private val orders = mutableListOf(
        OrderApiResponse(
            id = 1L, orderNumber = "ORD-2405-001", storeId = 1L, storeName = "남산 베이커리",
            customerName = "김민준", status = OrderStatus.Pending.apiValue, pickupCode = "2847", pickupTime = "19:30",
            totalAmount = 5320, createdAt = "2024-05-15T18:45:00",
            items = listOf(OrderItemApiResponse(1L, 1L, "크루아상", "🥐", 2, 2660)),
        ),
        OrderApiResponse(
            id = 2L, orderNumber = "ORD-2405-002", storeId = 1L, storeName = "남산 베이커리",
            customerName = "이서연", status = OrderStatus.Pending.apiValue, pickupCode = "1593", pickupTime = "19:00",
            totalAmount = 6000, createdAt = "2024-05-15T18:50:00",
            items = listOf(OrderItemApiResponse(2L, 2L, "소금빵", "🍞", 3, 2000)),
        ),
        OrderApiResponse(
            id = 3L, orderNumber = "ORD-2405-003", storeId = 1L, storeName = "남산 베이커리",
            customerName = "박지호", status = OrderStatus.Confirmed.apiValue, pickupCode = "7621", pickupTime = "20:00",
            totalAmount = 3375, createdAt = "2024-05-15T18:30:00",
            items = listOf(OrderItemApiResponse(3L, 3L, "바게트", "🥖", 1, 3375)),
        ),
        OrderApiResponse(
            id = 4L, orderNumber = "ORD-2405-004", storeId = 1L, storeName = "남산 베이커리",
            customerName = "최수아", status = OrderStatus.Confirmed.apiValue, pickupCode = "0000", pickupTime = "19:00",
            totalAmount = 4480, createdAt = "2024-05-15T18:20:00",
            items = listOf(OrderItemApiResponse(4L, 4L, "시나몬롤", "🌀", 2, 2240)),
        ),
        OrderApiResponse(
            id = 5L, orderNumber = "ORD-2405-005", storeId = 1L, storeName = "남산 베이커리",
            customerName = "정우진", status = OrderStatus.PickedUp.apiValue, pickupCode = "3948", pickupTime = "18:30",
            totalAmount = 2660, createdAt = "2024-05-15T17:30:00",
            items = listOf(OrderItemApiResponse(1L, 1L, "크루아상", "🥐", 1, 2660)),
        ),
        OrderApiResponse(
            id = 6L, orderNumber = "ORD-2405-006", storeId = 1L, storeName = "남산 베이커리",
            customerName = "강하은", status = OrderStatus.PickedUp.apiValue, pickupCode = "5731", pickupTime = "18:00",
            totalAmount = 6750, createdAt = "2024-05-15T17:00:00",
            items = listOf(OrderItemApiResponse(3L, 3L, "바게트", "🥖", 2, 3375)),
        ),
    )

    private val notifications = mutableListOf(
        NotificationApiResponse(
            id = 1L, storeId = 1L, storeName = "남산 베이커리",
            message = "오늘 베이커리 마감 1시간 전! 크루아상과 소금빵이 할인 중이에요 🥐",
            sentAt = "2024-05-15T18:00:00", recipientCount = 42,
        ),
        NotificationApiResponse(
            id = 2L, storeId = 1L, storeName = "남산 베이커리",
            message = "오늘의 마감 특가! 바게트 25% 할인, 수량 한정입니다 🥖",
            sentAt = "2024-05-14T19:30:00", recipientCount = 38,
        ),
    )

    // ── 인증 ─────────────────────────────────────────────────────
    override suspend fun kakaoLogin(req: KakaoLoginRequest) = ApiResponse<LoginData>(400, "mock", null)
    override suspend fun debugLogin(req: DebugLoginRequest) = ApiResponse<LoginData>(400, "mock", null)
    override suspend fun logout(memberId: Long) = ApiResponse(200, "ok", Unit)
    override suspend fun registerFcmToken(req: FcmTokenRequest) = ApiResponse(200, "ok", Unit)

    // ── 멤버 ─────────────────────────────────────────────────────
    override suspend fun getMyInfo(memberId: Long) = ApiResponse(200, "ok", MemberMeResponse(
        memberId = 1L, nickname = "테스트판매자", role = "SELLER"
    ))

    // ── 판매 상품 ─────────────────────────────────────────────────
    override suspend fun getSaleItems(sellerId: Long) = ApiResponse(200, "ok", saleItems.toList())

    override suspend fun createSaleItem(sellerId: Long, req: SaleItemCreateRequest): ApiResponse<SaleItemApiResponse> {
        val newId = (saleItems.maxOfOrNull { it.id } ?: 0L) + 1L
        val item = SaleItemApiResponse(
            id = newId,
            menuItemId = req.menuItemId,
            name = req.name,
            emoji = menus.firstOrNull { it.id == req.menuItemId }?.displayEmoji,
            originalPrice = req.originalPrice,
            discountedPrice = req.discountPrice,
            discountRate = CommerceCore.discountRate(req.originalPrice, req.discountPrice),
            remainingItems = req.quantityTotal,
            totalItems = req.quantityTotal,
            status = SaleStatus.Available.apiValue,
            pickupStart = req.pickupStart,
            pickupEnd = req.pickupEnd,
        )
        saleItems.add(item)
        return ApiResponse(200, "ok", item)
    }

    override suspend fun updateSaleStatus(id: Long, sellerId: Long, req: UpdateSaleStatusRequest): ApiResponse<SaleItemApiResponse> {
        val idx = saleItems.indexOfFirst { it.id == id }
        if (idx < 0) return ApiResponse(404, "not found", null)
        saleItems[idx] = saleItems[idx].copy(status = req.status)
        return ApiResponse(200, "ok", saleItems[idx])
    }

    override suspend fun updateSaleItem(id: Long, sellerId: Long, req: UpdateSaleItemRequest): ApiResponse<SaleItemApiResponse> {
        val idx = saleItems.indexOfFirst { it.id == id }
        if (idx < 0) return ApiResponse(404, "not found", null)
        saleItems[idx] = saleItems[idx].copy(
            originalPrice = req.originalPrice ?: saleItems[idx].originalPrice,
            discountedPrice = req.discountPrice ?: saleItems[idx].discountedPrice,
            remainingItems = req.quantityRemaining ?: saleItems[idx].remainingItems,
        )
        return ApiResponse(200, "ok", saleItems[idx])
    }

    override suspend fun cancelSaleItem(id: Long, sellerId: Long): ApiResponse<Unit> {
        val idx = saleItems.indexOfFirst { it.id == id }
        if (idx >= 0) saleItems[idx] = saleItems[idx].copy(status = SaleStatus.Expired.apiValue)
        return ApiResponse(200, "ok", Unit)
    }

    // ── 메뉴 ─────────────────────────────────────────────────────
    override suspend fun getMenus(sellerId: Long) = ApiResponse(200, "ok", menus.toList())

    override suspend fun addMenuWithImage(
        sellerId: Long,
        name: RequestBody,
        originalPrice: RequestBody,
        description: RequestBody?,
        allergenInfo: RequestBody?,
        image: MultipartBody.Part?,
    ): ApiResponse<MenuItemApiResponse> = ApiResponse(400, "not supported in mock", null)

    override suspend fun updateMenu(menuItemId: Long, sellerId: Long, req: MenuItemUpdateRequest): ApiResponse<MenuItemApiResponse> {
        val idx = menus.indexOfFirst { it.id == menuItemId }
        if (idx < 0) return ApiResponse(404, "not found", null)
        menus[idx] = menus[idx].copy(
            name = req.name ?: menus[idx].name,
            originalPrice = req.originalPrice ?: menus[idx].originalPrice,
        )
        return ApiResponse(200, "ok", menus[idx])
    }

    override suspend fun deleteMenu(menuItemId: Long, sellerId: Long): ApiResponse<Unit> {
        menus.removeIf { it.id == menuItemId }
        return ApiResponse(200, "ok", Unit)
    }

    // ── 주문 ─────────────────────────────────────────────────────
    override suspend fun getOrders(sellerId: Long) = ApiResponse(200, "ok", orders.toList())

    override suspend fun updateOrderStatus(orderId: Long, sellerId: Long, req: UpdateOrderStatusRequest): ApiResponse<OrderApiResponse> {
        val idx = orders.indexOfFirst { it.id == orderId }
        if (idx < 0) return ApiResponse(404, "not found", null)
        if (!CommerceCore.canTransition(orders[idx].status, req.status, allowRepeat = true)) {
            return ApiResponse(400, "invalid order transition", null)
        }
        orders[idx] = orders[idx].copy(status = req.status)
        return ApiResponse(200, "ok", orders[idx])
    }

    override suspend fun confirmPickup(orderId: Long, sellerId: Long, req: ConfirmPickupRequest): ApiResponse<OrderApiResponse> {
        val idx = orders.indexOfFirst { it.id == orderId && it.pickupCode == req.pickupCode && it.orderStatus.canMoveTo(OrderStatus.PickedUp) }
        if (idx < 0) return ApiResponse(400, "invalid pickup code", null)
        orders[idx] = orders[idx].copy(status = OrderStatus.PickedUp.apiValue)
        return ApiResponse(200, "ok", orders[idx])
    }

    override suspend fun verifyPickupCode(sellerId: Long, code: String): ApiResponse<OrderApiResponse> {
        val order = orders.firstOrNull { it.pickupCode == code && it.orderStatus.canMoveTo(OrderStatus.PickedUp) }
        return ApiResponse(200, if (order != null) "ok" else "not found", order)
    }

    // ── 가게 ─────────────────────────────────────────────────────
    override suspend fun getMyStore(sellerId: Long) = ApiResponse(200, "ok", _store)

    override suspend fun updateStore(sellerId: Long, req: UpdateStoreRequest): ApiResponse<StoreApiResponse> {
        _store = _store.copy(
            address = req.address ?: _store.address,
            phone = req.phone ?: _store.phone,
            closingTime = req.closingTime ?: _store.closingTime,
        )
        return ApiResponse(200, "ok", _store)
    }

    // ── 알림 ─────────────────────────────────────────────────────
    override suspend fun sendNotification(sellerId: Long, req: SendNotificationRequest): ApiResponse<NotificationApiResponse> {
        val notif = NotificationApiResponse(
            id = (notifications.maxOfOrNull { it.id } ?: 0L) + 1L,
            storeId = 1L,
            storeName = "남산 베이커리",
            message = req.message,
            sentAt = java.time.LocalDateTime.now().toString().substring(0, 19),
            recipientCount = 35,
        )
        notifications.add(0, notif)
        return ApiResponse(200, "ok", notif)
    }

    override suspend fun getNotifications(sellerId: Long) = ApiResponse(200, "ok", notifications.toList())

    private val pending = mutableMapOf<Pair<Long, SettlementWithdrawRequest>, SettlementItem>()

    override suspend fun getSettlements(sellerId: Long, year: Int, month: Int): ApiResponse<SettlementListResponse> {
        pending[sellerId to SettlementWithdrawRequest(year, month)]?.let {
            return ApiResponse(200, "ok", SettlementListResponse(listOf(it)))
        }
        val total = orders.filter { it.orderStatus in listOf(OrderStatus.PickedUp, OrderStatus.Completed) }.sumOf { it.totalAmount }
        val fee = CommerceCore.settlementFee(total)
        return ApiResponse(
            200,
            "ok",
            SettlementListResponse(
                listOf(
                    SettlementItem(
                        settlementId = 0,
                        periodStart = "%04d-%02d-01".format(year, month),
                        periodEnd = "%04d-%02d-%02d".format(year, month, java.time.YearMonth.of(year, month).lengthOfMonth()),
                        totalSales = total,
                        platformFee = fee,
                        settlementAmount = total - fee,
                        status = OrderStatus.Pending.apiValue,
                        settledAt = null,
                    )
                )
            )
        )
    }

    override suspend fun requestWithdrawal(sellerId: Long, req: SettlementWithdrawRequest): ApiResponse<SettlementItem> {
        val item = getSettlements(sellerId, req.year, req.month).data?.settlements?.firstOrNull()
            ?: SettlementItem(0, "${req.year}-${req.month}-01", "${req.year}-${req.month}-${java.time.YearMonth.of(req.year, req.month).lengthOfMonth()}", 0, 0, 0, OrderStatus.Pending.apiValue, null)
        val saved = pending.getOrPut(sellerId to req) { item.copy(settlementId = pending.size + 1L) }
        return ApiResponse(200, "ok", saved)
    }

    // ── 매출 ─────────────────────────────────────────────────────
    override suspend fun getSales(sellerId: Long, period: String, date: String?): ApiResponse<SalesApiResponse> {
        val weeklyBase = listOf(
            DailySales("05.09", 32500), DailySales("05.10", 28000),
            DailySales("05.11", 0),     DailySales("05.12", 41000),
            DailySales("05.13", 35500), DailySales("05.14", 52000),
            DailySales("05.15", 18000),
        )
        val salesData = when (period) {
            SalesPeriod.Day.apiValue -> {
                val d = date?.let { runCatching { java.time.LocalDate.parse(it) }.getOrDefault(java.time.LocalDate.now()) } ?: java.time.LocalDate.now()
                val seed = d.dayOfYear + d.year * 365
                val amount = if (seed % 5 == 0) 0 else 8000 + (seed % 19) * 2000
                listOf(DailySales(d.format(java.time.format.DateTimeFormatter.ofPattern("MM.dd")), amount))
            }
            SalesPeriod.Month.apiValue -> (1..15).map { d ->
                DailySales("05.%02d".format(d), if (d % 7 == 0) 0 else 12000 + d * 1300)
            }
            else -> weeklyBase
        }

        val hasSales = salesData.any { it.amount > 0 }
        val topMenus = if (!hasSales) emptyList() else listOf(
            TopMenu("크루아상", "🥐", 42),
            TopMenu("소금빵", "🍞", 31),
            TopMenu("시나몬롤", "🌀", 24),
        )

        return ApiResponse(
            200, "ok",
            SalesApiResponse(
                todaySales = salesData.sumOf { it.amount },
                listedQuantity = 120L,
                pickedUpQuantity = topMenus.sumOf { it.count.toLong() },
                buyerCount = if (hasSales) 30 else 0,
                repeatBuyerCount = if (hasSales) 8 else 0,
                hourlyUnits = List(24) { hour -> topMenus.getOrNull(hour - 17)?.count?.toLong() ?: 0L },
                todayOrderCount = if (hasSales) 40 else 0,
                salesData = salesData,
                topMenus = topMenus,
            ),
        )
    }
}
