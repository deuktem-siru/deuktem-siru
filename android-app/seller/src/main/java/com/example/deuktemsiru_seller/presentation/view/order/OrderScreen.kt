package com.example.deuktemsiru_seller.presentation.view.order

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruEmptyState
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruStatusBadge
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.data.repository.NotificationPreferences
import com.example.deuktemsiru_seller.data.repository.appSession
import com.example.deuktemsiru_seller.domain.model.OrderApiResponse
import com.example.deuktemsiru_seller.domain.model.OrderStatus
import com.example.deuktemsiru_seller.domain.model.UpdateOrderStatusRequest
import com.example.deuktemsiru_seller.domain.order.OrderModel
import com.example.deuktemsiru_seller.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_seller.presentation.widget.composeBadge
import com.example.deuktemsiru_seller.util.LocalNotificationHelper
import com.example.deuktemsiru_seller.util.failureMessage
import com.example.deuktemsiru_seller.util.isSellerAuthFailure
import com.example.deuktemsiru_seller.util.toWon
import com.example.deuktemsiru_seller.util.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.time.Duration
import java.time.LocalDateTime
import java.time.OffsetDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderScreen(
    appModel: AppViewModel,
    initialTab: Int,
    onConsumeInitialTab: () -> Unit,
    onOpenPickupVerify: () -> Unit,
    onBadgeUpdated: (Int) -> Unit,
    onAuthFailure: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()
    val model = remember { OrderModel() }

    var currentTab by remember { mutableIntStateOf(initialTab) }
    var orders by remember { mutableStateOf<List<OrderApiResponse>>(emptyList()) }
    var actionBusy by remember { mutableStateOf(false) }
    var detailOrder by remember { mutableStateOf<OrderApiResponse?>(null) }

    suspend fun refreshOrders(selectTab: Int = currentTab, silent: Boolean = false) {
        if (!session.isLoggedIn()) return
        try {
            val fresh = appModel.getOrders(RetrofitClient.memberId).data.orEmpty()
            val hasNew = model.hasNewPendingOrders(fresh)
            model.orders = fresh
            orders = fresh
            currentTab = selectTab
            onBadgeUpdated(fresh.count { it.orderStatus == OrderStatus.Pending })
            if (silent && hasNew) context.toast("새 주문이 도착했어요.")
        } catch (e: Exception) {
            if (e.isSellerAuthFailure()) {
                session.clear()
                context.toast("다시 로그인해주세요.")
                onAuthFailure()
                return
            }
            if (e is HttpException && e.code() == 404) {
                model.orders = emptyList()
                orders = emptyList()
                onBadgeUpdated(0)
                return
            }
            if (!silent) context.toast("주문 목록을 불러오지 못했어요.")
        }
    }

    LaunchedEffect(initialTab) {
        onConsumeInitialTab()
        refreshOrders(selectTab = initialTab, silent = false)
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            refreshOrders(selectTab = currentTab, silent = true)
        }
    }

    fun updateStatus(order: OrderApiResponse, nextStatus: OrderStatus, nextTab: Int) {
        if (actionBusy) return
        actionBusy = true
        scope.launch {
            try {
                val updated = appModel.updateOrderStatus(
                    orderId = order.id,
                    sellerId = RetrofitClient.memberId,
                    req = UpdateOrderStatusRequest(nextStatus.apiValue),
                ).data
                if (updated != null) {
                    model.replace(updated)
                    when (nextStatus) {
                        OrderStatus.Confirmed -> {
                            if (NotificationPreferences(context).isEnabled("new_order")) {
                                LocalNotificationHelper.show(context, "🛍️ 주문 수락됨", order.orderNumber ?: "")
                            }
                            context.toast("${order.orderNumber ?: "주문"} 수락 완료")
                        }
                        OrderStatus.Cancelled -> context.toast("${order.orderNumber ?: "주문"} 거절됨")
                        OrderStatus.PickedUp -> {
                            LocalNotificationHelper.show(context, "🎉 픽업 완료", "+${order.totalAmount.toWon()}")
                            context.toast("픽업 완료 처리됐어요")
                        }
                        else -> Unit
                    }
                    detailOrder = null
                    refreshOrders(selectTab = nextTab, silent = false)
                }
            } catch (e: Exception) {
                if (e.isSellerAuthFailure()) {
                    session.clear()
                    context.toast("다시 로그인해주세요.")
                    onAuthFailure()
                    return@launch
                }
                context.toast(e.failureMessage("상태 업데이트"))
                refreshOrders(selectTab = currentTab, silent = true)
            } finally {
                actionBusy = false
            }
        }
    }

    val tabCounts = mapOf(
        0 to model.ordersForTab(0, orders).size,
        1 to model.ordersForTab(1, orders).size,
        3 to model.ordersForTab(3, orders).size,
    )
    val visibleOrders = model.ordersForTab(currentTab, orders)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("주문 관리", style = MaterialTheme.typography.headlineSmall, color = palette.text)
            IconButton(onClick = onOpenPickupVerify) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "픽업 코드 확인", tint = palette.primary)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                Triple(0, "신규", tabCounts[0] ?: 0),
                Triple(1, "준비 중", tabCounts[1] ?: 0),
                Triple(3, "완료", tabCounts[3] ?: 0),
            ).forEach { (tabIdx, label, count) ->
                val selected = currentTab == tabIdx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { currentTab = tabIdx },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) palette.primaryFixed else palette.card,
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "$label $count",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else palette.textMuted,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (visibleOrders.isEmpty()) {
            val msg = when (currentTab) {
                0 -> "새로운 주문이 없어요"
                1 -> "준비중인 주문이 없어요"
                else -> "완료된 주문이 없어요"
            }
            SiruEmptyState(emoji = "📋", title = msg, body = "새 주문이 들어오면 실시간으로 갱신돼요.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(visibleOrders, key = { it.id }) { order ->
                    val badge = order.orderStatus.composeBadge(palette, order.status)
                    SiruCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { detailOrder = order },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = order.orderNumber ?: "#${order.id}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.text,
                            )
                            SiruStatusBadge(text = badge.text, backgroundColor = badge.background, contentColor = badge.content)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = order.items.joinToString(", ") { item ->
                                val e = item.emoji?.let { "$it " } ?: ""
                                "$e${item.displayName} × ${item.quantity}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSub,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = when (currentTab) {
                                    0 -> "픽업 ${order.pickupTime.orEmpty()}"
                                    1 -> elapsedLabel(order.createdAt).ifBlank { "픽업 ${order.pickupTime.orEmpty()}" }
                                    else -> "픽업 ${order.pickupTime.orEmpty()}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                            )
                            Text(
                                text = order.totalAmount.toWon(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.text,
                            )
                        }

                        if (currentTab == 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SiruOutlinedButton(
                                    text = "거절",
                                    enabled = !actionBusy && order.orderStatus.canMoveTo(OrderStatus.Cancelled),
                                    borderColor = palette.danger,
                                    contentColor = palette.danger,
                                    modifier = Modifier.weight(1f),
                                    onClick = { updateStatus(order, OrderStatus.Cancelled, currentTab) },
                                )
                                SiruPrimaryButton(
                                    text = "수락",
                                    enabled = !actionBusy && order.orderStatus.canMoveTo(OrderStatus.Confirmed),
                                    modifier = Modifier.weight(1f),
                                    onClick = { updateStatus(order, OrderStatus.Confirmed, 1) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    detailOrder?.let { order ->
        val badge = order.orderStatus.composeBadge(palette, order.status)
        val nextAction = when {
            order.orderStatus.canMoveTo(OrderStatus.Confirmed) -> ("수락하기" to OrderStatus.Confirmed) to 1
            order.orderStatus.canMoveTo(OrderStatus.PickedUp) -> ("픽업 완료 처리" to OrderStatus.PickedUp) to 3
            else -> null
        }
        ModalBottomSheet(
            onDismissRequest = { detailOrder = null },
            containerColor = palette.card,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(order.orderNumber ?: "#${order.id}", style = MaterialTheme.typography.titleLarge, color = palette.text)
                        Text(order.createdAt.take(16).replace("T", " "), style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                    SiruStatusBadge(text = badge.text, backgroundColor = badge.background, contentColor = badge.content)
                }
                if (!order.customerName.isNullOrBlank()) {
                    Text("고객: ${order.customerName}", style = MaterialTheme.typography.bodyMedium, color = palette.textSub)
                }
                Text("픽업 시간: ${order.pickupTime.orEmpty()}", style = MaterialTheme.typography.bodyMedium, color = palette.textSub)
                Text(
                    "픽업 코드: ${order.pickupCode?.chunked(2)?.joinToString("-") ?: "-"}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary,
                )
                HorizontalDivider(color = palette.borderLight)
                order.items.forEach { item ->
                    val emoji = item.emoji?.let { "$it " } ?: ""
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$emoji${item.displayName} × ${item.quantity}", style = MaterialTheme.typography.bodyMedium, color = palette.text)
                        Text((item.price * item.quantity).toWon(), style = MaterialTheme.typography.bodyMedium, color = palette.textSub)
                    }
                }
                HorizontalDivider(color = palette.borderLight)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("총 결제 금액", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    Text(order.totalAmount.toWon(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.primary)
                }
                if (nextAction != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SiruPrimaryButton(
                        text = nextAction.first.first,
                        enabled = !actionBusy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { updateStatus(order, nextAction.first.second, nextAction.second) },
                    )
                }
            }
        }
    }
}

private fun elapsedLabel(createdAt: String): String = try {
    val created = runCatching { OffsetDateTime.parse(createdAt) }
        .getOrElse { LocalDateTime.parse(createdAt).atOffset(OffsetDateTime.now().offset) }
    val minutes = Duration.between(created, OffsetDateTime.now()).toMinutes()
    when {
        minutes < 1 -> "방금 전"
        minutes < 60 -> "${minutes}분 경과"
        else -> "${minutes / 60}시간 ${minutes % 60}분 경과"
    }
} catch (_: Exception) {
    ""
}
