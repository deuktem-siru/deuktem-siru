package com.example.deuktemsiru_buyer.presentation.view.onboarding

import android.widget.Toast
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deuktemsiru.common.isKakaoLoginCancelled
import com.deuktemsiru.common.loginWithKakao
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_buyer.BuildConfig
import com.example.deuktemsiru_buyer.data.repository.appSession
import com.example.deuktemsiru_buyer.domain.model.DebugLoginRequest
import com.example.deuktemsiru_buyer.domain.model.KakaoLoginRequest
import com.example.deuktemsiru_buyer.domain.model.SiruLinkRequest
import com.example.deuktemsiru_buyer.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_buyer.util.toast
import kotlinx.coroutines.launch

private enum class LoginType { KAKAO, DEBUG }

@Composable
fun OnboardingScreen(
    appModel: AppViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateHome: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val scope = rememberCoroutineScope()
    val palette = SiruTheme.palette

    var loadingType by remember { mutableStateOf<LoginType?>(null) }

    LaunchedEffect(Unit) {
        if (session.isLoggedIn()) {
            onNavigateHome()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "🛍️", fontSize = 64.sp)
            Text(
                text = "득템시루",
                style = MaterialTheme.typography.displaySmall,
                color = palette.primary,
            )
            Text(
                text = "반가워요!\n근처 매장의 마감 할인 음식을 구하고\n시루 혜택까지 챙겨보세요",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textSub,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SiruPrimaryButton(
                text = if (loadingType == LoginType.KAKAO) "카카오 로그인 중..." else "카카오로 시작하기",
                enabled = loadingType == null,
                containerColor = Color(0xFFFEE500),
                contentColor = Color(0xFF191919),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    loadingType = LoginType.KAKAO
                    context.loginWithKakao(
                        onToken = { kakaoToken ->
                            scope.launch {
                                try {
                                    val loginData = appModel.kakaoLogin(
                                        KakaoLoginRequest(kakaoAccessToken = kakaoToken, role = "CONSUMER"),
                                    ).data
                                    if (loginData == null) {
                                        context.toast("로그인에 실패했어요")
                                        loadingType = null
                                        return@launch
                                    }
                                    session.saveLogin(loginData)
                                    onLoginSuccess()
                                    onNavigateHome()
                                } catch (_: Exception) {
                                    context.toast("서버 로그인에 실패했어요. 잠시 후 다시 시도해주세요.", Toast.LENGTH_LONG)
                                    loadingType = null
                                }
                            }
                        },
                        onError = { error ->
                            if (!error.isKakaoLoginCancelled()) {
                                context.toast("카카오 로그인에 실패했어요")
                            }
                            loadingType = null
                        },
                    )
                },
            )

            if (BuildConfig.DEBUG) {
                SiruOutlinedButton(
                    text = if (loadingType == LoginType.DEBUG) "디버그 로그인 중..." else "디버그 로그인",
                    enabled = loadingType == null,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        loadingType = LoginType.DEBUG
                        scope.launch {
                            try {
                                val response = appModel.debugLogin(DebugLoginRequest())
                                val loginData = response.data
                                if (loginData == null) {
                                    context.toast(response.message.ifBlank { "디버그 로그인에 실패했어요" })
                                    loadingType = null
                                    return@launch
                                }
                                session.saveLogin(loginData)
                                onLoginSuccess()
                                onNavigateHome()
                            } catch (_: Exception) {
                                context.toast("디버그 로그인 서버 연결에 실패했어요.", Toast.LENGTH_LONG)
                                loadingType = null
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
fun TermsScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    val palette = SiruTheme.palette
    var termsChecked by remember { mutableStateOf(false) }
    var privacyChecked by remember { mutableStateOf(false) }
    var marketingChecked by remember { mutableStateOf(false) }
    var policyDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val allChecked = termsChecked && privacyChecked && marketingChecked
    val canContinue = termsChecked && privacyChecked

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SiruTopBar(title = "약관 동의", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "반가워요!\n아래 약관에 동의하면\n아까운 음식 구하기 시작!",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.text,
            )

            SiruCard(modifier = Modifier.fillMaxWidth()) {
                TermCheckRow(
                    label = "전체 동의",
                    checked = allChecked,
                    bold = true,
                    onCheckedChange = { checked ->
                        termsChecked = checked
                        privacyChecked = checked
                        marketingChecked = checked
                    },
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = palette.borderLight)
                TermCheckRow(
                    label = "이용약관 동의 (필수)",
                    checked = termsChecked,
                    onCheckedChange = { termsChecked = it },
                    onDetailClick = {
                        policyDialog = "이용약관" to
                            "득템시루는 마감 할인 상품 탐색과 픽업 예약을 돕는 서비스입니다.\n\n사용자는 정확한 주문 정보와 픽업 시간을 확인해야 하며, 매장과 서비스 운영을 방해하는 행위를 할 수 없습니다. 주문 취소와 환불은 매장 준비 상태와 서비스 정책에 따라 제한될 수 있습니다."
                    },
                )
                TermCheckRow(
                    label = "개인정보 처리방침 동의 (필수)",
                    checked = privacyChecked,
                    onCheckedChange = { privacyChecked = it },
                    onDetailClick = {
                        policyDialog = "개인정보 처리방침" to
                            "득템시루는 로그인, 주문, 픽업 안내, 고객 문의 처리를 위해 필요한 최소한의 정보를 사용합니다.\n\n처리 항목에는 카카오 계정 식별자, 닉네임, 주문 내역, 픽업 코드, 알림 수신 내역이 포함될 수 있습니다. 위치 정보는 주변 매장과 경로 안내를 위해 사용자의 동의가 있을 때만 활용합니다."
                    },
                )
                TermCheckRow(
                    label = "혜택 알림 수신 동의 (선택)",
                    checked = marketingChecked,
                    onCheckedChange = { marketingChecked = it },
                    onDetailClick = {
                        policyDialog = "혜택 알림 수신 안내" to
                            "혜택 알림에 동의하면 찜한 매장의 할인 소식, 픽업 가능 상품, 이벤트 안내를 받을 수 있습니다.\n\n마케팅 알림 수신 동의는 선택 항목이며, 동의하지 않아도 기본 서비스 이용에는 제한이 없습니다."
                    },
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp),
        ) {
            SiruPrimaryButton(
                text = "동의하고 계속하기",
                enabled = canContinue,
                modifier = Modifier.fillMaxWidth(),
                onClick = onContinue,
            )
        }
    }

    policyDialog?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { policyDialog = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { policyDialog = null }) { Text("확인") }
            },
        )
    }
}

@Composable
private fun TermCheckRow(
    label: String,
    checked: Boolean,
    bold: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
    onDetailClick: (() -> Unit)? = null,
) {
    val palette = SiruTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = palette.primaryFixed),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = palette.text,
            modifier = Modifier.weight(1f),
        )
        if (onDetailClick != null) {
            TextButton(onClick = onDetailClick) {
                Text("보기", color = palette.textMuted)
            }
        }
    }
}

@Composable
fun SiruLinkScreen(
    appModel: AppViewModel,
    returnToPayment: Boolean,
    onLinked: () -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val scope = rememberCoroutineScope()
    val palette = SiruTheme.palette
    var linking by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Text(text = "💚", fontSize = 44.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "시흥화폐 시루 연동",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.text,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "시루 계정을 연동하면 5% 추가 인센티브와 즉시 차감 결제를 사용할 수 있어요.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSub,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SiruPrimaryButton(
                text = if (linking) "연동 중..." else "시루 계정 연동하기",
                enabled = !linking,
                containerColor = palette.siruGreenFixed,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    linking = true
                    scope.launch {
                        runCatching {
                            appModel.linkSiru(SiruLinkRequest("local-siru-${session.memberId}")).data
                        }.onSuccess { member ->
                            session.isSiruLinked = member?.isSiruLinked ?: true
                            session.siruBalance = member?.siruBalance ?: 0
                            context.toast("시루 계정이 연동됐어요.")
                            onLinked()
                        }.onFailure {
                            context.toast("시루 연동에 실패했어요.")
                            linking = false
                        }
                    }
                },
            )
            SiruOutlinedButton(
                text = if (returnToPayment) "돌아가기" else "나중에 하기",
                enabled = !linking,
                modifier = Modifier.fillMaxWidth(),
                onClick = onSkip,
            )
        }
    }
}
