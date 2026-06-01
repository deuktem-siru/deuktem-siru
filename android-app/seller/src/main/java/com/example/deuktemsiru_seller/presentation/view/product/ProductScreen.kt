package com.example.deuktemsiru_seller.presentation.view.product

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.deuktemsiru_seller.domain.sales.suggestedPrice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruEmptyState
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruStatusBadge
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.core.CommerceCore
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.data.repository.appSession
import com.example.deuktemsiru_seller.domain.model.SaleItemApiResponse
import com.example.deuktemsiru_seller.domain.model.SaleStatus
import com.example.deuktemsiru_seller.domain.model.UpdateSaleItemRequest
import com.example.deuktemsiru_seller.domain.model.UpdateSaleStatusRequest
import com.example.deuktemsiru_seller.presentation.widget.composeBadge
import com.example.deuktemsiru_seller.util.failureMessage
import com.example.deuktemsiru_seller.util.isSellerAuthFailure
import com.example.deuktemsiru_seller.util.toWon
import com.example.deuktemsiru_seller.util.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

@Composable
fun ProductScreen(
    onAddProduct: () -> Unit,
    onAuthFailure: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var items by remember { mutableStateOf<List<SaleItemApiResponse>>(emptyList()) }
    var editingItem by remember { mutableStateOf<SaleItemApiResponse?>(null) }
    var cancelTarget by remember { mutableStateOf<SaleItemApiResponse?>(null) }

    fun loadSaleItems() {
        if (!session.isLoggedIn()) return
        scope.launch {
            runCatching {
                items = RetrofitClient.api.getSaleItems(RetrofitClient.memberId).data.orEmpty()
            }.onFailure { error ->
                if (error.isSellerAuthFailure()) {
                    session.clear()
                    context.toast("판매자 계정으로 다시 로그인해주세요.")
                    onAuthFailure()
                    return@onFailure
                }
                if (error is HttpException && error.code() == 404) {
                    items = emptyList()
                    return@onFailure
                }
                val result = snackbarHostState.showSnackbar("상품 목록을 불러오지 못했어요", actionLabel = "다시 시도하기")
                if (result == SnackbarResult.ActionPerformed) loadSaleItems()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { loadSaleItems() }

    fun updateStatus(itemId: Long, status: String) {
        scope.launch {
            runCatching {
                RetrofitClient.api.updateSaleStatus(itemId, RetrofitClient.memberId, UpdateSaleStatusRequest(status))
                loadSaleItems()
            }.onFailure { error ->
                if (error.isSellerAuthFailure()) {
                    session.clear()
                    onAuthFailure()
                    return@onFailure
                }
                context.toast(error.failureMessage("상태 변경"))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("상품 관리", style = MaterialTheme.typography.headlineSmall, color = palette.text)
                TextButton(onClick = onAddProduct) {
                    Text("+ 새 상품 등록", color = palette.primary)
                }
            }

            if (items.isEmpty()) {
                SiruEmptyState(
                    emoji = "📦",
                    title = "오늘 등록된 상품이 없어요",
                    body = "새 상품을 등록해 마감 할인을 시작해보세요.",
                    actionLabel = "+ 새 상품 등록",
                    onAction = onAddProduct,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        val badge = item.saleStatus.composeBadge(palette, item.status)
                        val isFinal = item.saleStatus.isFinal
                        val isLegacyPaused = item.saleStatus == SaleStatus.SoldOut && item.remainingItems > 0
                        val isStatusChangeable = !isFinal && (item.saleStatus != SaleStatus.SoldOut || isLegacyPaused)
                        val isUnavailable = item.saleStatus in setOf(SaleStatus.Paused, SaleStatus.SoldOut)

                        SiruCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.emoji ?: "🍽️",
                                    fontSize = 28.sp,
                                    modifier = Modifier.alpha(if (isUnavailable) 0.35f else 1f),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.text,
                                        textDecoration = if (isUnavailable) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier.alpha(if (isUnavailable) 0.55f else 1f),
                                    )
                                    Text(
                                        text = "${item.discountedPrice.toWon()} · 잔여 ${item.remainingItems}/${item.totalItems}개 · ${item.displayPickupTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSub,
                                        modifier = Modifier.alpha(if (isUnavailable) 0.45f else 1f),
                                    )
                                }
                                SiruStatusBadge(text = badge.text, backgroundColor = badge.background, contentColor = badge.content)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val availableActive = item.saleStatus == SaleStatus.Available
                                val pausedActive = item.saleStatus == SaleStatus.Paused || isLegacyPaused
                                if (availableActive) {
                                    SiruPrimaryButton(
                                        text = "판매중",
                                        enabled = isStatusChangeable,
                                        modifier = Modifier.weight(1f),
                                        onClick = { updateStatus(item.id, SaleStatus.Available.apiValue) },
                                    )
                                } else {
                                    SiruOutlinedButton(
                                        text = "판매중",
                                        enabled = isStatusChangeable,
                                        modifier = Modifier.weight(1f),
                                        onClick = { updateStatus(item.id, SaleStatus.Available.apiValue) },
                                    )
                                }
                                if (pausedActive) {
                                    SiruPrimaryButton(
                                        text = "일시중지",
                                        enabled = isStatusChangeable,
                                        modifier = Modifier.weight(1f),
                                        onClick = { updateStatus(item.id, SaleStatus.Paused.apiValue) },
                                    )
                                } else {
                                    SiruOutlinedButton(
                                        text = "일시중지",
                                        enabled = isStatusChangeable,
                                        modifier = Modifier.weight(1f),
                                        onClick = { updateStatus(item.id, SaleStatus.Paused.apiValue) },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { editingItem = item }) {
                                    Text("수정", color = palette.primary)
                                }
                                TextButton(onClick = { cancelTarget = item }) {
                                    Text(if (isFinal) "삭제" else "취소", color = palette.danger)
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp),
        )
    }

    editingItem?.let { item ->
        var floor by remember(item.id) { mutableStateOf("") }
        var priceText by remember(item.id) { mutableStateOf(item.discountedPrice.toString()) }
        var qtyText by remember(item.id) { mutableStateOf(item.remainingItems.toString()) }
        var priceError by remember(item.id) { mutableStateOf<String?>(null) }
        var qtyError by remember(item.id) { mutableStateOf<String?>(null) }
        var saving by remember(item.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!saving) editingItem = null },
            title = { Text("상품 수정") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; priceError = null },
                        label = { Text("할인가 (원)") },
                        isError = priceError != null,
                        supportingText = priceError?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it; qtyError = null },
                        label = { Text("잔여 수량") },
                        isError = qtyError != null,
                        supportingText = qtyError?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    val end = item.pickupEnd?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() }
                    if (end != null) {
                        OutlinedTextField(floor, { if (it.length <= 10 && it.all { c -> c in '0'..'9' }) floor = it },
                            label = { Text("최저 판매가 (원, 선택)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        val zone = java.time.ZoneId.of("Asia/Seoul")
                        var now by remember { mutableStateOf(java.time.LocalTime.now(zone)) }
                        androidx.compose.runtime.LaunchedEffect(item.id) {
                            while (true) {
                                kotlinx.coroutines.delay((60L - now.second) * 1000)
                                now = java.time.LocalTime.now(zone)
                            }
                        }
                        val minutes = end.toSecondOfDay() / 60 - now.toSecondOfDay() / 60
                        val price = suggestedPrice(item.originalPrice, floor.toIntOrNull() ?: 1, minutes, qtyText.toIntOrNull() ?: 0)
                        if (price != null && price < item.discountedPrice) {
                            TextButton(enabled = !saving, onClick = { priceText = price.toString(); priceError = null }) {
                                Text("마감 ${minutes}분 전 · 권장가 ${price.toWon()} 적용")
                            }
                        }
                    }
                    Text("픽업시간: ${item.displayPickupTime}", style = MaterialTheme.typography.bodySmall, color = palette.textSub)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        val newPrice = priceText.toIntOrNull()
                        val newQty = qtyText.toIntOrNull()
                        if (floor.isNotEmpty() && (floor.toIntOrNull() ?: 0) !in 1..(newPrice ?: 0)) {
                            priceError = "최저가는 1원 이상, 할인가 이하여야 해요."
                            return@TextButton
                        }
                        if (newPrice == null || !CommerceCore.validPrice(item.originalPrice, newPrice)) {
                            priceError = "정가보다 낮은 1원 이상의 가격을 입력해 주세요."
                            return@TextButton
                        }
                        if (newQty == null || newQty < 0) {
                            qtyError = "0개 이상의 수량을 입력해 주세요."
                            return@TextButton
                        }
                        saving = true
                        scope.launch {
                            try {
                                RetrofitClient.api.updateSaleItem(
                                    item.id,
                                    RetrofitClient.memberId,
                                    UpdateSaleItemRequest(discountPrice = newPrice, quantityRemaining = newQty),
                                )
                                editingItem = null
                                context.toast("상품을 수정했어요")
                                loadSaleItems()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                if (error.isSellerAuthFailure()) {
                                    session.clear()
                                    onAuthFailure()
                                } else {
                                    context.toast(error.failureMessage("상품 수정"))
                                }
                            } finally {
                                saving = false
                            }
                        }
                    },
                ) { Text("저장하기") }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { editingItem = null }) { Text("취소") }
            },
        )
    }

    cancelTarget?.let { item ->
        val isFinal = item.saleStatus.isFinal
        val label = if (isFinal) "삭제" else "취소"
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("상품 $label") },
            text = { Text("${item.name} 상품을 ${label}할까요?") },
            confirmButton = {
                TextButton(onClick = {
                    val target = item
                    cancelTarget = null
                    scope.launch {
                        runCatching {
                            if (isFinal) {
                                RetrofitClient.api.cancelSaleItem(target.id, RetrofitClient.memberId)
                            } else {
                                RetrofitClient.api.updateSaleStatus(
                                    target.id,
                                    RetrofitClient.memberId,
                                    UpdateSaleStatusRequest(SaleStatus.Expired.apiValue),
                                )
                            }
                            context.toast("상품이 ${label}됐어요")
                            loadSaleItems()
                        }.onFailure { error ->
                            if (error.isSellerAuthFailure()) {
                                session.clear()
                                onAuthFailure()
                            } else {
                                context.toast(error.failureMessage(label))
                            }
                        }
                    }
                }) { Text("${label}하기", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) { Text("닫기") }
            },
        )
    }
}
