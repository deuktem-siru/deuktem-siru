package com.example.deuktemsiru_seller.presentation.view.mypage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.data.repository.NotificationPreferences
import com.example.deuktemsiru_seller.data.repository.appSession
import com.example.deuktemsiru_seller.domain.model.SettlementWithdrawRequest
import com.example.deuktemsiru_seller.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_seller.util.toWon
import com.example.deuktemsiru_seller.util.toast
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun MyPageScreen(
    onOpenStoreInfo: () -> Unit,
    onOpenAccountInfo: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenSettlement: () -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette

    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("마이", style = MaterialTheme.typography.headlineSmall, color = palette.text)

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🏪", fontSize = 36.sp)
                Column {
                    Text(session.nickname.ifBlank { "내 가게" }, style = MaterialTheme.typography.titleLarge, color = palette.text)
                    Text("Member #${session.memberId}", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
            }
        }

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            SellerMenuRow("가게 정보 관리", onOpenStoreInfo)
            HorizontalDivider(color = palette.borderLight)
            SellerMenuRow("계정 정보", onOpenAccountInfo)
            HorizontalDivider(color = palette.borderLight)
            SellerMenuRow("알림 설정", onOpenNotificationSettings)
            HorizontalDivider(color = palette.borderLight)
            SellerMenuRow("정산 관리", onOpenSettlement)
        }

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            SellerMenuRow("고객센터") {
                infoDialog = "고객센터" to "운영시간: 평일 09:00 – 18:00\n전화: 1588-0000\n이메일: help@siru.co.kr"
            }
            HorizontalDivider(color = palette.borderLight)
            SellerMenuRow("서비스 이용약관") {
                infoDialog = "서비스 이용약관" to
                    "득템시루 판매자 서비스 이용약관\n\n판매자는 본 서비스를 통해 마감 할인 상품을 등록하고 관리할 수 있습니다.\n\n자세한 약관은 공식 웹사이트를 참고해주세요."
            }
        }

        SiruOutlinedButton(
            text = "로그아웃",
            borderColor = palette.danger,
            contentColor = palette.danger,
            modifier = Modifier.fillMaxWidth(),
            onClick = { showLogoutDialog = true },
        )

        Text(
            text = "득템시루 판매자 v1.0  |  Member #${session.memberId}",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
        )
    }

    infoDialog?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { infoDialog = null }) { Text("확인") } },
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("로그아웃") },
            text = { Text("로그아웃 하시겠어요?") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) { Text("로그아웃", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("취소") }
            },
        )
    }
}

@Composable
fun AccountInfoScreen(
    appModel: AppViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette

    var email by remember { mutableStateOf("불러오는 중…") }
    var storeName by remember { mutableStateOf(session.nickname.ifBlank { "—" }) }
    var showSnsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching {
            val me = appModel.getMyInfo(RetrofitClient.memberId).data
            email = me?.email?.takeIf { it.isNotBlank() } ?: "카카오 소셜 계정"
            storeName = (me?.nickname ?: session.nickname).ifBlank { "—" }
        }.onFailure {
            email = "카카오 소셜 계정"
            context.toast("계정 정보를 불러올 수 없어요.")
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SiruTopBar(title = "계정 정보", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SiruCard(modifier = Modifier.fillMaxWidth()) {
                InfoRow("이메일", email)
                HorizontalDivider(color = palette.borderLight)
                InfoRow("판매자 ID", "#${session.memberId}")
                HorizontalDivider(color = palette.borderLight)
                InfoRow("매장명", storeName)
                HorizontalDivider(color = palette.borderLight)
                InfoRow("사업자번호", "정보 없음")
            }

            SiruOutlinedButton(
                text = "SNS 연동 안내 (인스타그램)",
                modifier = Modifier.fillMaxWidth(),
                onClick = { showSnsDialog = true },
            )
        }
    }

    if (showSnsDialog) {
        AlertDialog(
            onDismissRequest = { showSnsDialog = false },
            title = { Text("SNS 연동") },
            text = {
                Text("인스타그램 계정은 현재 매장 홍보 채널로 수동 관리됩니다.\n\n프로필 또는 게시물 링크를 고객 알림 문구에 포함하면 구매자에게 바로 노출할 수 있어요. 정식 OAuth 연동은 운영 서버 도입 후 연결하는 흐름으로 분리해두는 것이 안전합니다.")
            },
            confirmButton = { TextButton(onClick = { showSnsDialog = false }) { Text("확인") } },
        )
    }
}

@Composable
fun SettlementScreen(
    appModel: AppViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var monthOffset by remember { mutableIntStateOf(0) }
    var totalSalesLabel by remember { mutableStateOf("—") }
    var commissionLabel by remember { mutableStateOf("—") }
    var settlementAmount by remember { mutableStateOf<Int?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf("—") }
    var showWithdrawConfirm by remember { mutableStateOf(false) }

    val target = LocalDate.now().minusMonths(monthOffset.toLong())

    fun loadSettlement() {
        totalSalesLabel = "—"
        commissionLabel = "—"
        settlementAmount = null
        status = null
        statusText = "—"
        scope.launch {
            runCatching {
                val item = appModel.getSettlements(
                    sellerId = RetrofitClient.memberId,
                    year = target.year,
                    month = target.monthValue,
                ).data?.settlements?.firstOrNull()
                val total = item?.totalSales ?: 0
                val fee = item?.platformFee ?: 0
                val net = item?.settlementAmount ?: 0
                totalSalesLabel = total.toWon()
                commissionLabel = fee.toWon()
                settlementAmount = net
                status = item?.status
                val baseLabel = when (item?.status) {
                    "COMPLETED" -> "지급 완료"
                    "REJECTED" -> "반려됨 — 다시 신청할 수 있어요."
                    "PENDING" -> "신청 대기"
                    else -> "—"
                }
                statusText = if (item?.estimateDiffers() == true) "$baseLabel · 서버 정산액 기준" else baseLabel
            }.onFailure {
                context.toast("데이터를 불러올 수 없어요.")
            }
        }
    }

    LaunchedEffect(monthOffset) { loadSettlement() }

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SiruTopBar(title = "정산 관리", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SiruCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { monthOffset++ }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "이전 달")
                    }
                    Text("${target.year}년 ${target.monthValue}월", style = MaterialTheme.typography.titleLarge, color = palette.text)
                    IconButton(enabled = monthOffset > 0, onClick = { if (monthOffset > 0) monthOffset-- }) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "다음 달",
                            tint = if (monthOffset > 0) palette.text else palette.border,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                InfoRow("총 매출", totalSalesLabel)
                InfoRow("플랫폼 수수료 (3%)", commissionLabel)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = palette.borderLight)
                InfoRow("정산 예정액", settlementAmount?.toWon() ?: "—", highlight = true)
                InfoRow("정산 상태", statusText)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            SiruPrimaryButton(
                text = "출금 신청",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val amount = settlementAmount
                    when {
                        amount == null -> context.toast("정산 데이터를 불러오는 중이에요.")
                        amount <= 0 -> context.toast("출금 가능한 금액이 없어요.")
                        status == "COMPLETED" -> context.toast("이미 지급이 완료된 정산이에요.")
                        else -> showWithdrawConfirm = true
                    }
                },
            )
        }
    }

    if (showWithdrawConfirm) {
        val amountWon = (settlementAmount ?: 0).toWon()
        AlertDialog(
            onDismissRequest = { showWithdrawConfirm = false },
            title = { Text("출금 신청") },
            text = { Text("정산 예정금액 ${amountWon}을 출금 신청하시겠어요?\n\n영업일 기준 3–5일 이내 등록된 계좌로 입금됩니다.") },
            confirmButton = {
                TextButton(onClick = {
                    showWithdrawConfirm = false
                    scope.launch {
                        runCatching {
                            appModel.requestWithdrawal(
                                RetrofitClient.memberId,
                                SettlementWithdrawRequest(target.year, target.monthValue),
                            )
                        }.onSuccess {
                            context.toast("출금 신청이 완료됐어요.")
                            loadSettlement()
                        }.onFailure {
                            context.toast("출금 신청에 실패했어요.")
                        }
                    }
                }) { Text("신청하기") }
            },
            dismissButton = {
                TextButton(onClick = { showWithdrawConfirm = false }) { Text("취소") }
            },
        )
    }
}

@Composable
fun NotificationSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { NotificationPreferences(context) }
    val palette = SiruTheme.palette

    var newOrder by remember { mutableStateOf(preferences.isEnabled("new_order")) }
    var pickupComplete by remember { mutableStateOf(preferences.isEnabled("pickup_complete")) }
    var saleComplete by remember { mutableStateOf(preferences.isEnabled("sale_complete")) }

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SiruTopBar(title = "알림 설정", onBack = onBack)
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(20.dp)) {
            SiruCard(modifier = Modifier.fillMaxWidth()) {
                SettingToggleRow("새 주문 알림", newOrder) {
                    newOrder = it
                    preferences.setEnabled("new_order", it)
                }
                HorizontalDivider(color = palette.borderLight)
                SettingToggleRow("픽업 완료 알림", pickupComplete) {
                    pickupComplete = it
                    preferences.setEnabled("pickup_complete", it)
                }
                HorizontalDivider(color = palette.borderLight)
                SettingToggleRow("판매 마감 알림", saleComplete) {
                    saleComplete = it
                    preferences.setEnabled("sale_complete", it)
                }
            }
        }
    }
}

@Composable
private fun SellerMenuRow(title: String, onClick: () -> Unit) {
    val palette = SiruTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.textMuted)
    }
}

@Composable
private fun InfoRow(label: String, value: String, highlight: Boolean = false) {
    val palette = SiruTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
        Text(
            value,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) palette.primary else palette.text,
        )
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = SiruTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.text)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
