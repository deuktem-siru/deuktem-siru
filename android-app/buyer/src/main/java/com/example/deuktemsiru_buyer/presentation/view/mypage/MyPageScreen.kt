package com.example.deuktemsiru_buyer.presentation.view.mypage

import com.example.deuktemsiru_buyer.data.remote.RetrofitClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_buyer.data.repository.appSession
import com.example.deuktemsiru_buyer.domain.member.gradeLabel
import com.example.deuktemsiru_buyer.domain.member.gradeProgress
import com.example.deuktemsiru_buyer.domain.member.nextGradeHint
import com.example.deuktemsiru_buyer.domain.model.UpdateNotificationSettingsRequest
import com.example.deuktemsiru_buyer.util.toast
import kotlinx.coroutines.launch

@Composable
fun MyPageScreen(
    onNavigateWishlist: () -> Unit,
    onLoggedOut: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var nickname by remember { mutableStateOf(session.nickname.ifBlank { "득템시루 회원" }) }
    var carbonKg by remember { mutableDoubleStateOf(0.0) }
    var totalOrders by remember { mutableIntStateOf(0) }
    var totalSaved by remember { mutableIntStateOf(0) }
    var ecoLevel by remember { mutableStateOf("새싹") }
    var ecoHint by remember { mutableStateOf(nextGradeHint(null, 0)) }
    var ecoProgress by remember { mutableFloatStateOf(0.2f) }
    var couponCount by remember { mutableIntStateOf(0) }
    var points by remember { mutableIntStateOf(0) }
    var wishlistCount by remember { mutableIntStateOf(0) }

    var showSiruDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var notifSettingsDialog by remember { mutableStateOf<List<Boolean>?>(null) }

    LaunchedEffect(Unit) {
        if (!session.isLoggedIn()) return@LaunchedEffect
        runCatching {
            val user = RetrofitClient.api.getMe().data ?: return@runCatching
            val stats = RetrofitClient.api.getMyStats().data
            val orders = stats?.totalOrders ?: 0
            val wCount = runCatching { RetrofitClient.api.getWishlist().data?.wishlists?.size }.getOrNull() ?: 0

            nickname = user.nickname
            carbonKg = stats?.totalCarbonSavedKg ?: 0.0
            totalOrders = orders
            totalSaved = stats?.totalSavedAmount ?: 0
            ecoLevel = gradeLabel(stats?.grade, orders)
            ecoHint = nextGradeHint(stats?.grade, orders)
            ecoProgress = gradeProgress(stats?.grade, orders)
            couponCount = stats?.couponCount ?: 0
            points = stats?.points ?: 0
            wishlistCount = wCount

            session.nickname = user.nickname
            session.isSiruLinked = user.isSiruLinked
            session.siruBalance = user.siruBalance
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
        Text(
            text = "마이페이지",
            style = MaterialTheme.typography.headlineSmall,
            color = palette.text,
        )

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Text(text = nickname, style = MaterialTheme.typography.titleLarge, color = palette.text)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "에코 레벨: $ecoLevel",
                style = MaterialTheme.typography.labelLarge,
                color = palette.siruGreen,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { ecoProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = palette.siruGreen,
                trackColor = palette.background,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = ecoHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        }

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Text("나의 탄소 절감량", style = MaterialTheme.typography.labelLarge, color = palette.textSub)
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "%.1f".format(carbonKg),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.siruGreen,
                )
                Text(
                    text = " kg CO₂",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textSub,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Text(
                text = "총 ${totalOrders}개의 음식을 구출하셨어요!",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.text,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "누적 절약 금액 %,d원".format(totalSaved),
                style = MaterialTheme.typography.labelLarge,
                color = palette.primary,
            )
        }

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatColumn("쿠폰함", couponCount.toString())
                StatColumn("포인트", "%,dP".format(points))
                StatColumn("찜", wishlistCount.toString())
            }
        }

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            MenuRow("시루 결제 관리") { showSiruDialog = true }
            HorizontalDivider(color = palette.borderLight)
            MenuRow("단골 상점") { onNavigateWishlist() }
            HorizontalDivider(color = palette.borderLight)
            MenuRow("알림 설정") {
                scope.launch {
                    runCatching { RetrofitClient.api.getNotificationSettings().data }
                        .onSuccess { settings ->
                            notifSettingsDialog = listOf(
                                settings?.newProduct ?: true,
                                settings?.pickupReminder ?: true,
                                settings?.orderConfirmed ?: true,
                                settings?.event ?: true,
                            )
                        }
                        .onFailure { context.toast("설정을 불러오지 못했어요.") }
                }
            }
        }

        SiruOutlinedButton(
            text = "로그아웃",
            borderColor = palette.danger,
            contentColor = palette.danger,
            modifier = Modifier.fillMaxWidth(),
            onClick = { showLogoutDialog = true },
        )
    }

    if (showSiruDialog) {
        AlertDialog(
            onDismissRequest = { showSiruDialog = false },
            title = { Text("시루 결제 관리") },
            text = {
                Text(
                    if (session.isSiruLinked) {
                        "현재 시루 잔액은 %,d원입니다.\n\n시루 결제 시 5% 추가 인센티브가 적용됩니다.".format(session.siruBalance)
                    } else {
                        "시루 계정이 아직 연동되지 않았어요.\n\n시루 결제 시 5% 추가 인센티브가 적용됩니다."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { showSiruDialog = false }) { Text("확인") }
            },
        )
    }

    notifSettingsDialog?.let { initialChecks ->
        val labels = listOf("새 상품 알림", "픽업 리마인드", "주문 상태 알림", "이벤트 알림")
        var checks by remember(initialChecks) { mutableStateOf(initialChecks) }
        AlertDialog(
            onDismissRequest = { notifSettingsDialog = null },
            title = { Text("알림 설정") },
            text = {
                Column {
                    labels.forEachIndexed { idx, label ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    checks = checks.toMutableList().also { it[idx] = !it[idx] }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checks[idx],
                                onCheckedChange = { checked ->
                                    checks = checks.toMutableList().also { it[idx] = checked }
                                },
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val saved = checks
                    notifSettingsDialog = null
                    scope.launch {
                        runCatching {
                            RetrofitClient.api.updateNotificationSettings(
                                UpdateNotificationSettingsRequest(
                                    newProduct = saved[0],
                                    pickupReminder = saved[1],
                                    orderConfirmed = saved[2],
                                    event = saved[3],
                                ),
                            )
                            context.toast("알림 설정을 저장했어요.")
                        }.onFailure {
                            context.toast("설정 저장에 실패했어요.")
                        }
                    }
                }) { Text("저장") }
            },
            dismissButton = {
                TextButton(onClick = { notifSettingsDialog = null }) { Text("취소") }
            },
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
                    scope.launch {
                        runCatching { RetrofitClient.api.logout() }
                        session.clear()
                        onLoggedOut()
                    }
                }) { Text("로그아웃", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("취소") }
            },
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    val palette = SiruTheme.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.text)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
    }
}

@Composable
private fun MenuRow(title: String, onClick: () -> Unit) {
    val palette = SiruTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge, color = palette.text)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.textMuted)
    }
}
