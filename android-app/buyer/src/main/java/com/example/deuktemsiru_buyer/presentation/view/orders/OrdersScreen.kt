package com.example.deuktemsiru_buyer.presentation.view.orders

import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deuktemsiru.common.ui.SiruEmptyState
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruStatusBadge
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.core.CommerceCore
import com.example.deuktemsiru_buyer.R
import com.example.deuktemsiru_buyer.data.repository.appSession
import com.example.deuktemsiru_buyer.domain.model.OrderDetailResponse
import com.example.deuktemsiru_buyer.domain.model.OrderListItemResponse
import com.example.deuktemsiru_buyer.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_buyer.presentation.widget.OrderHistoryCard
import com.example.deuktemsiru_buyer.presentation.widget.QrCodeImage
import com.example.deuktemsiru_buyer.util.formatPrice
import com.example.deuktemsiru_buyer.util.orderStatusLabel
import com.example.deuktemsiru_buyer.util.toHourMinute
import com.example.deuktemsiru_buyer.util.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    appModel: AppViewModel,
    onBrowseStores: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var orders by remember { mutableStateOf<List<OrderListItemResponse>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var selectedOrderId by remember { mutableStateOf<Long?>(null) }

    fun loadOrders() {
        if (!session.isLoggedIn()) {
            loading = false
            return
        }
        loading = true
        failed = false
        scope.launch {
            try {
                orders = appModel.getOrders().data.orEmpty()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { loadOrders() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Text(
            text = "주문내역",
            style = MaterialTheme.typography.headlineSmall,
            color = palette.text,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )

        when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.primary)
                }
            }
            failed -> {
                SiruEmptyState(
                    emoji = "⚠️",
                    title = stringResource(R.string.orders_error_title),
                    body = stringResource(R.string.load_error_body),
                    actionLabel = stringResource(R.string.retry_action),
                    onAction = { loadOrders() },
                )
            }
            orders.isEmpty() -> {
                SiruEmptyState(
                    emoji = "🛍️",
                    title = stringResource(R.string.orders_empty_title),
                    body = stringResource(R.string.orders_empty_body),
                    actionLabel = stringResource(R.string.browse_stores),
                    onAction = onBrowseStores,
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(orders, key = { it.orderId }) { order ->
                        OrderHistoryCard(
                            order = order,
                            onClick = { selectedOrderId = order.orderId },
                        )
                    }
                }
            }
        }
    }

    selectedOrderId?.let { orderId ->
        OrderDetailModalSheet(
            orderId = orderId,
            appModel = appModel,
            onDismiss = { selectedOrderId = null },
            onOrderCancelled = {
                selectedOrderId = null
                loadOrders()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetailModalSheet(
    orderId: Long,
    appModel: AppViewModel,
    onDismiss: () -> Unit,
    onOrderCancelled: () -> Unit,
) {
    val context = LocalContext.current
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var detail by remember { mutableStateOf<OrderDetailResponse?>(null) }
    var showCancelConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(orderId) {
        try {
            detail = appModel.getOrder(orderId).data
        } catch (_: Exception) {
            context.toast("상세 정보를 불러오지 못했어요.")
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
    ) {
        val current = detail
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = palette.primary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(current.storeName, style = MaterialTheme.typography.titleLarge, color = palette.text)
                        Text("#${current.orderId}", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                    SiruStatusBadge(
                        text = orderStatusLabel(current.status),
                        backgroundColor = palette.primaryLight,
                        contentColor = palette.primaryDark,
                    )
                }

                HorizontalDivider(color = palette.borderLight)

                current.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${item.productName} × ${item.quantity}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.text,
                        )
                        Text(
                            (item.unitPrice * item.quantity).formatPrice(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSub,
                        )
                    }
                }

                HorizontalDivider(color = palette.borderLight)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("픽업 시간", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                    Text(
                        current.pickupTime?.toHourMinute() ?: "미정",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.text,
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("총 결제 금액", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    Text(
                        current.totalPrice.formatPrice(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                    )
                }

                val code = current.pickupCode
                if (!code.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QrCodeImage(code = code, size = 156.dp)
                        Text(
                            text = code,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                            color = palette.text,
                        )
                    }
                }

                if (CommerceCore.canTransition(current.status, "CANCELLED")) {
                    SiruOutlinedButton(
                        text = "주문 취소하기",
                        borderColor = palette.danger,
                        contentColor = palette.danger,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showCancelConfirm = true },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    val current = detail
    if (showCancelConfirm && current != null) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("주문을 취소할까요?") },
            text = { Text("${current.storeName} 주문을 취소하면 되돌릴 수 없어요.") },
            confirmButton = {
                TextButton(onClick = {
                    showCancelConfirm = false
                    scope.launch {
                        try {
                            appModel.cancelOrder(current.orderId)
                            context.toast("주문이 취소됐어요.")
                            onOrderCancelled()
                        } catch (_: Exception) {
                            context.toast("취소에 실패했어요.")
                        }
                    }
                }) { Text("취소하기", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) { Text("돌아가기") }
            },
        )
    }
}
