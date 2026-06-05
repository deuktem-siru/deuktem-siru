package com.example.deuktemsiru_buyer.presentation.view.pickup

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruStatusBadge
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.deuktemsiru.core.CommerceCore
import com.example.deuktemsiru_buyer.data.repository.appSession
import com.example.deuktemsiru_buyer.domain.model.OrderDetailResponse
import com.example.deuktemsiru_buyer.domain.model.Result
import com.example.deuktemsiru_buyer.domain.model.minutesUntilClose
import com.example.deuktemsiru_buyer.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_buyer.presentation.viewmodel.StoreViewModel
import com.example.deuktemsiru_buyer.presentation.widget.QrCodeImage
import com.example.deuktemsiru_buyer.presentation.widget.rememberCountdownLabel
import com.example.deuktemsiru_buyer.util.formatPrice
import com.example.deuktemsiru_buyer.util.toHourMinute
import com.example.deuktemsiru_buyer.util.toast
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PickupScreen(
    storeId: Long,
    appModel: AppViewModel,
    storeViewModel: StoreViewModel,
    onBack: () -> Unit,
    onDirections: (destLat: Double, destLng: Double, destName: String) -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val orderId = remember { session.lastOrderId }

    var order by remember { mutableStateOf<OrderDetailResponse?>(null) }
    var storeName by remember { mutableStateOf("") }
    var storeAddress by remember { mutableStateOf("") }
    var storePhone by remember { mutableStateOf("") }
    var storeLat by remember { mutableDoubleStateOf(0.0) }
    var storeLng by remember { mutableDoubleStateOf(0.0) }
    var countdownSeconds by remember { mutableLongStateOf(42 * 60L) }

    LaunchedEffect(storeId) {
        if (storeId <= 0L) return@LaunchedEffect
        when (val result = storeViewModel.getStore(storeId)) {
            is Result.Success -> {
                val store = result.data
                storeLat = store.latitude
                storeLng = store.longitude
                if (storeName.isBlank()) storeName = store.name
                storeAddress = store.address
                storePhone = store.phone
            }
            is Result.Error -> Unit
        }
    }

    LaunchedEffect(orderId) {
        if (orderId <= 0L) return@LaunchedEffect
        while (true) {
            val loaded = runCatching { appModel.getOrder(orderId).data }.getOrNull()
            if (loaded != null) {
                order = loaded
                storeName = loaded.storeName
                if (CommerceCore.canTransition(loaded.status, "PICKED_UP")) {
                    val pickupEnd = loaded.pickupTime?.substringAfter("~", loaded.pickupTime)
                    countdownSeconds = if (pickupEnd == null) 42 * 60L else minutesUntilClose(pickupEnd) * 60L
                    break
                }
            }
            delay(5_000L)
        }
    }

    val currentOrder = order
    val isConfirmed = currentOrder != null && CommerceCore.canTransition(currentOrder.status, "PICKED_UP")
    val pickupCode = currentOrder?.pickupCode.orEmpty().ifBlank { "----" }
    val pickupEnd = currentOrder?.pickupTime?.substringAfter("~", currentOrder.pickupTime)
    val countdownLabel = rememberCountdownLabel(countdownSeconds)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SiruTopBar(title = "픽업 안내", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SiruCard(modifier = Modifier.fillMaxWidth()) {
                SiruStatusBadge(
                    text = if (isConfirmed) "픽업 대기 중" else "수락 대기 중",
                    backgroundColor = if (isConfirmed) palette.successLight else palette.warningLight,
                    contentColor = if (isConfirmed) palette.success else palette.warning,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = storeName.ifBlank { "주문 확인 중" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.text,
                )
                if (storeAddress.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = storeAddress, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }

                if (!isConfirmed) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "판매자가 주문을 수락하면 픽업 코드와 QR이 자동으로 표시돼요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSub,
                    )
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (pickupEnd != null) "${pickupEnd.toHourMinute()}까지 픽업" else "픽업 시간 확인 중",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primary,
                        )
                        Text(
                            text = "남은 시간 $countdownLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                        if (pickupCode != "----") {
                            QrCodeImage(code = pickupCode, size = 180.dp)
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        val clipboard =
                                            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("픽업코드", pickupCode))
                                        context.toast("픽업 코드가 복사되었어요")
                                    },
                                ),
                            color = palette.background,
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("픽업 코드", style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = pickupCode,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 4.sp,
                                    color = palette.text,
                                    textAlign = TextAlign.Center,
                                )
                                Text("길게 눌러 복사", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                        }
                    }
                }
            }

            if (currentOrder != null) {
                SiruCard(modifier = Modifier.fillMaxWidth()) {
                    Text("주문 내역", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = currentOrder.items.joinToString(", ") { "${it.productName} x${it.quantity}" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSub,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "결제 금액 ${currentOrder.totalPrice.formatPrice()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SiruOutlinedButton(
                text = "전화하기",
                modifier = Modifier.weight(1f),
                onClick = {
                    if (storePhone.isBlank()) {
                        context.toast("전화번호를 불러오는 중...")
                    } else {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$storePhone")))
                    }
                },
            )
            SiruPrimaryButton(
                text = "길찾기",
                modifier = Modifier.weight(1f),
                onClick = {
                    if (storeLat == 0.0 && storeLng == 0.0) {
                        context.toast("가게 위치를 불러오는 중이에요")
                    } else {
                        onDirections(storeLat, storeLng, storeName.ifBlank { "도착지" })
                    }
                },
            )
        }
    }
}
