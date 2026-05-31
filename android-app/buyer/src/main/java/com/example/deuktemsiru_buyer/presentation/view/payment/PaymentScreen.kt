package com.example.deuktemsiru_buyer.presentation.view.payment

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruFloatingActionBar
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruStatusBadge
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_buyer.R
import com.example.deuktemsiru_buyer.data.repository.appSession
import com.example.deuktemsiru_buyer.domain.model.Result
import com.example.deuktemsiru_buyer.domain.payment.PaymentDraft
import com.example.deuktemsiru_buyer.domain.payment.cartPaymentDraft
import com.example.deuktemsiru_buyer.domain.payment.pickupTimeSlots
import com.example.deuktemsiru_buyer.domain.payment.storePaymentDraft
import com.example.deuktemsiru_buyer.presentation.viewmodel.PaymentViewModel
import com.example.deuktemsiru_buyer.data.repository.RemoteStoreRepository
import com.example.deuktemsiru_buyer.util.formatPrice
import com.example.deuktemsiru_buyer.util.toHourMinute
import com.example.deuktemsiru_buyer.util.toast
import kotlinx.coroutines.launch

@Composable
fun PaymentScreen(
    storeId: Long,
    menuId: Long,
    totalPrice: Int,
    fromCart: Boolean,
    initialPickupTime: String?,
    autoPayAfterLink: Boolean,
    storeRepository: RemoteStoreRepository,
    paymentModel: PaymentViewModel,
    onBack: () -> Unit,
    onNavigateToSiruLink: (PaymentDraft, String?) -> Unit,
    onPaymentSuccess: (Long) -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()
    val submitting by paymentModel.submitting.collectAsStateWithLifecycle()

    val requestId = androidx.compose.runtime.saveable.rememberSaveable(storeId, menuId, fromCart) { java.util.UUID.randomUUID().toString() }
    var draft by remember { mutableStateOf<PaymentDraft?>(null) }
    var loading by remember { mutableStateOf(true) }
    var slots by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedPickupTime by remember { mutableStateOf(initialPickupTime?.takeIf { it.isNotBlank() }) }
    var siruLinked by remember { mutableStateOf(session.isSiruLinked) }
    var siruBalance by remember { mutableIntStateOf(session.siruBalance) }
    var autoPayConsumed by remember { mutableStateOf(false) }

    suspend fun syncSiru(): Boolean {
        val synced = session.syncMe()
        if (synced) {
            siruLinked = session.isSiruLinked
            siruBalance = session.siruBalance
        }
        return synced
    }

    fun startPayment(currentDraft: PaymentDraft) {
        val pickup = selectedPickupTime
        if (pickup == null) {
            context.toast("선택 가능한 픽업 시간이 없어요.")
            return
        }
        scope.launch {
            syncSiru()
            if (!session.isSiruLinked) {
                context.toast("시루 계정 연동 후 결제할 수 있어요.")
                onNavigateToSiruLink(currentDraft, pickup)
                return@launch
            }
            if (currentDraft.orderItems.isEmpty()) {
                context.toast("주문 가능한 메뉴가 없어요.")
                return@launch
            }
            runCatching {
                paymentModel.submitOrder(currentDraft, pickup)
                onPaymentSuccess(currentDraft.storeId)
            }.onFailure {
                context.toast("결제 중 오류가 발생했어요.")
            }
        }
    }

    LaunchedEffect(storeId, menuId, fromCart) {
        if (storeId <= 0L) {
            context.toast("주문할 가게를 확인할 수 없어요.")
            onBack()
            return@LaunchedEffect
        }
        launch { syncSiru() }
        val loadedDraft = if (fromCart) {
            cartPaymentDraft(storeId)
        } else {
            when (val res = storeRepository.getStore(storeId)) {
                is Result.Success -> storePaymentDraft(res.data, menuId, totalPrice)
                is Result.Error -> {
                    context.toast("가게 정보를 불러오지 못했어요.")
                    onBack()
                    return@LaunchedEffect
                }
            }
        }
        draft = loadedDraft.copy(requestId = requestId)
        val computedSlots = pickupTimeSlots(loadedDraft.pickupStart, loadedDraft.pickupEnd)
        slots = computedSlots
        selectedPickupTime = selectedPickupTime?.takeIf(computedSlots::contains) ?: computedSlots.firstOrNull()
        loading = false
    }

    LaunchedEffect(draft, selectedPickupTime, autoPayAfterLink, autoPayConsumed) {
        val currentDraft = draft ?: return@LaunchedEffect
        if (autoPayAfterLink && !autoPayConsumed && selectedPickupTime != null && currentDraft.orderItems.isNotEmpty()) {
            autoPayConsumed = true
            startPayment(currentDraft)
        }
    }

    val currentDraft = draft
    val memberCode = session.memberId.takeIf { it > 0L } ?: 0L
    val orderCode = session.lastOrderId.takeIf { it > 0L } ?: memberCode
    val tradeId = "SIRU-%06d-%04d".format(memberCode % 1_000_000, orderCode % 10_000)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SiruTopBar(title = stringResource(R.string.payment_title), onBack = onBack)

            if (loading || currentDraft == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.primary)
                }
            } else {
                val discountAmount = (currentDraft.originalTotal - currentDraft.discountedTotal).coerceAtLeast(0)
                val cashback = currentDraft.discountedTotal * 5 / 100
                val balanceAfter = (siruBalance - currentDraft.discountedTotal).coerceAtLeast(0)
                val canOrder = selectedPickupTime != null && currentDraft.orderItems.isNotEmpty()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = currentDraft.storeName,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.text,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentDraft.menuSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSub,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when {
                                !canOrder -> "지금은 주문할 수 없어요. 다른 메뉴를 골라 주세요."
                                selectedPickupTime != null -> "오늘 ${selectedPickupTime!!.toHourMinute()} 픽업"
                                else -> formatPickupRange(currentDraft.pickupStart, currentDraft.pickupEnd)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (canOrder) palette.primary else palette.danger,
                        )
                    }

                    if (slots.isNotEmpty()) {
                        SiruCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.label_pickup_time_select),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.text,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp),
                            ) {
                                itemsIndexed(slots) { index, time ->
                                    val isSelected = time == selectedPickupTime
                                    val label = if (index == slots.lastIndex && slots.size > 1) "$time\n마감 직전" else time
                                    Surface(
                                        modifier = Modifier
                                            .widthIn(min = 84.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { selectedPickupTime = time },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) palette.primaryLight else palette.background,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) palette.primary else palette.borderLight,
                                        ),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) palette.primary else palette.text,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.payment_siru_wallet_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.text,
                                )
                                Text(
                                    text = stringResource(R.string.payment_siru_wallet_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                            SiruStatusBadge(
                                text = stringResource(
                                    if (siruLinked) R.string.payment_siru_linked else R.string.payment_siru_unlinked,
                                ),
                                backgroundColor = if (siruLinked) palette.successLight else palette.warningLight,
                                contentColor = if (siruLinked) palette.success else palette.warning,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        PaymentLine("보유 잔액", siruBalance.formatPrice())
                        PaymentLine("결제 후 잔액", balanceAfter.formatPrice())
                        PaymentLine("인센티브 적립 예정 (5%)", cashback.formatPrice(), highlight = palette.siruGreen)
                        PaymentLine("거래번호", tradeId)
                    }

                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "결제 금액",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PaymentLine("상품 금액", currentDraft.originalTotal.formatPrice())
                        PaymentLine("득템 할인", "-${discountAmount.formatPrice()}", highlight = palette.primary)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.borderLight)
                        PaymentLine(
                            "최종 결제 금액",
                            currentDraft.discountedTotal.formatPrice(),
                            bold = true,
                            highlight = palette.text,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${discountAmount.formatPrice()}을 절약하고 음식 ${currentDraft.itemCount}개를 구해요",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.siruGreen,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        if (currentDraft != null) {
            val canOrder = selectedPickupTime != null && currentDraft.orderItems.isNotEmpty()
            SiruFloatingActionBar(modifier = Modifier.align(Alignment.BottomCenter)) {
                SiruPrimaryButton(
                    text = when {
                        !canOrder -> "다른 메뉴 고르기"
                        submitting -> stringResource(R.string.payment_processing_siru)
                        else -> stringResource(R.string.btn_pay_siru, currentDraft.discountedTotal.formatPrice())
                    },
                    enabled = !submitting,
                    containerColor = if (canOrder) palette.siruGreenFixed else palette.primaryFixed,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (!canOrder) onBack() else startPayment(currentDraft)
                    },
                )
            }
        }
    }
}

@Composable
private fun PaymentLine(
    label: String,
    value: String,
    bold: Boolean = false,
    highlight: Color? = null,
) {
    val palette = SiruTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (bold) palette.text else palette.textSub,
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = highlight ?: palette.text,
        )
    }
}

private fun formatPickupRange(startTime: String?, endTime: String?): String = when {
    !startTime.isNullOrBlank() && !endTime.isNullOrBlank() ->
        "오늘 ${startTime.toHourMinute()} ~ ${endTime.toHourMinute()} 픽업"
    !endTime.isNullOrBlank() -> "오늘 ${endTime.toHourMinute()}까지 픽업"
    else -> "픽업 시간 확인 중"
}
