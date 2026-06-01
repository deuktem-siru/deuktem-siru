package com.example.deuktemsiru_seller.presentation.view.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruStatusBadge
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_seller.R
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.data.repository.appSession
import com.example.deuktemsiru_seller.domain.model.OrderStatus
import com.example.deuktemsiru_seller.domain.model.SaleItemApiResponse
import com.example.deuktemsiru_seller.domain.model.SaleStatus
import com.example.deuktemsiru_seller.presentation.widget.composeBadge
import com.example.deuktemsiru_seller.util.toWon
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateOrderTab: (Int) -> Unit,
    onNavigateSales: () -> Unit,
    onNavigateProduct: () -> Unit,
    onNavigateNotification: () -> Unit,
    onNavigateProductListing: () -> Unit,
    onNavigatePickupVerify: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var storeName by remember { mutableStateOf(session.nickname.ifBlank { "내 가게" }) }
    var closingLabel by remember { mutableStateOf("마감 시간 미설정") }
    var todaySales by remember { mutableIntStateOf(0) }
    var todayOrderCount by remember { mutableIntStateOf(0) }
    var newCount by remember { mutableIntStateOf(0) }
    var preparingCount by remember { mutableIntStateOf(0) }
    var pickedUpCount by remember { mutableIntStateOf(0) }
    var activeItems by remember { mutableStateOf<List<SaleItemApiResponse>>(emptyList()) }
    var selectedItem by remember { mutableStateOf<SaleItemApiResponse?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!session.isLoggedIn()) return@LifecycleEventEffect
        scope.launch {
            runCatching {
                RetrofitClient.api.getMyStore(RetrofitClient.memberId).data?.let { store ->
                    storeName = store.name
                    closingLabel = store.closingTime?.let { "마감 $it" } ?: "마감 시간 미설정"
                }
            }
            runCatching {
                val items = RetrofitClient.api.getSaleItems(RetrofitClient.memberId).data.orEmpty()
                activeItems = items.filter { it.saleStatus == SaleStatus.Available && it.remainingItems > 0 }
            }
        }
        scope.launch {
            runCatching {
                RetrofitClient.api.getSales(RetrofitClient.memberId).data?.let { sales ->
                    todaySales = sales.todaySales
                    todayOrderCount = sales.todayOrderCount
                }
            }
            runCatching {
                val orders = RetrofitClient.api.getOrders(RetrofitClient.memberId).data.orEmpty()
                newCount = orders.count { it.orderStatus == OrderStatus.Pending }
                preparingCount = orders.count { it.orderStatus == OrderStatus.Confirmed }
                pickedUpCount = orders.count { it.orderStatus == OrderStatus.PickedUp }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = storeName, style = MaterialTheme.typography.headlineSmall, color = palette.text)
                Spacer(modifier = Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SiruStatusBadge(
                        text = stringResource(R.string.store_status_open),
                        backgroundColor = palette.successLight,
                        contentColor = palette.success,
                    )
                    Text(text = closingLabel, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
            }
            IconButton(onClick = onNavigatePickupVerify) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "픽업 코드 확인", tint = palette.primary)
            }
            IconButton(onClick = onNavigateNotification) {
                Icon(Icons.Default.Notifications, contentDescription = "단골 알림", tint = palette.text)
            }
        }

        SiruCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = palette.primaryFixed,
            borderColor = palette.primaryFixed,
            onClick = { onNavigateOrderTab(0) },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.today_sales_label), style = MaterialTheme.typography.bodySmall, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(todaySales.toWon(), style = MaterialTheme.typography.displaySmall, color = Color.White)
                }
                SiruStatusBadge(
                    text = "${todayOrderCount}건",
                    backgroundColor = palette.primaryLight,
                    contentColor = palette.primaryDark,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickStat("판매", "${todayOrderCount}건") { onNavigateOrderTab(3) }
                QuickStat("매출 분석", "보기") { onNavigateSales() }
                QuickStat("단골 알림", "발송") { onNavigateNotification() }
            }
        }

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Text("실시간 주문 현황", style = MaterialTheme.typography.titleMedium, color = palette.text)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OrderSummaryBadge("신규", newCount, palette.warning) { onNavigateOrderTab(0) }
                OrderSummaryBadge("준비 중", preparingCount, palette.success) { onNavigateOrderTab(1) }
                OrderSummaryBadge("픽업 완료", pickedUpCount, palette.textSub) { onNavigateOrderTab(3) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SiruPrimaryButton(
                text = stringResource(R.string.btn_register_menu),
                modifier = Modifier.weight(1f),
                onClick = onNavigateProductListing,
            )
            SiruOutlinedButton(
                text = "픽업 코드 확인",
                modifier = Modifier.weight(1f),
                onClick = onNavigatePickupVerify,
            )
        }

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.active_menus_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text,
                )
                TextButton(onClick = onNavigateProduct) {
                    Text("전체 보기", color = palette.primary)
                }
            }
            if (activeItems.isEmpty()) {
                Text(
                    text = stringResource(R.string.empty_menus),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                activeItems.forEachIndexed { idx, item ->
                    if (idx > 0) HorizontalDivider(color = palette.borderLight)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedItem = item }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = item.emoji ?: "🍽️", fontSize = 26.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, color = palette.text)
                            Text(
                                text = "잔여 ${item.remainingItems}개 · ${item.discountedPrice.toWon()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSub,
                            )
                        }
                        SiruStatusBadge(
                            text = item.displayPickupTime.ifBlank { "오늘" },
                            backgroundColor = palette.warningLight,
                            contentColor = palette.warning,
                        )
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        val badge = item.saleStatus.composeBadge(palette, item.status)
        ModalBottomSheet(
            onDismissRequest = { selectedItem = null },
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
                    Text("${item.emoji ?: "🛍️"} ${item.name}", style = MaterialTheme.typography.titleLarge, color = palette.text)
                    SiruStatusBadge(text = badge.text, backgroundColor = badge.background, contentColor = badge.content)
                }
                Text("할인가 ${item.discountedPrice.toWon()} (정가 ${item.originalPrice.toWon()})", color = palette.primary, fontWeight = FontWeight.Bold)
                Text("재고 ${item.remainingItems} / ${item.totalItems}개", style = MaterialTheme.typography.bodyMedium, color = palette.textSub)
                Text("픽업 ${item.displayPickupTime}", style = MaterialTheme.typography.bodyMedium, color = palette.textSub)
                Spacer(modifier = Modifier.height(6.dp))
                SiruPrimaryButton(
                    text = "상품 관리로 이동",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        selectedItem = null
                        onNavigateProduct()
                    },
                )
            }
        }
    }
}

@Composable
private fun RowScope.QuickStat(label: String, value: String, onClick: () -> Unit) {
    val palette = SiruTheme.palette
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.primary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
    }
}

@Composable
private fun RowScope.OrderSummaryBadge(
    label: String,
    count: Int,
    accent: Color,
    onClick: () -> Unit,
) {
    val palette = SiruTheme.palette
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.background)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(count.toString(), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = accent)
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSub)
    }
}
