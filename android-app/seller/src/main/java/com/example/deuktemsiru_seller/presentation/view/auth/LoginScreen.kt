package com.example.deuktemsiru_seller.presentation.view.auth

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deuktemsiru.common.isKakaoLoginCancelled
import com.deuktemsiru.common.loginWithKakao
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_seller.BuildConfig
import com.example.deuktemsiru_seller.data.repository.appSession
import com.example.deuktemsiru_seller.domain.model.DebugLoginRequest
import com.example.deuktemsiru_seller.domain.model.KakaoLoginRequest
import com.example.deuktemsiru_seller.domain.model.LoginData
import com.example.deuktemsiru_seller.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_seller.util.toast
import kotlinx.coroutines.launch
import java.util.Locale

private enum class SellerLoginType { KAKAO, DEBUG }

private val debugSellerEmails = mapOf(
    "bakery" to "bakery@test.com",
    "oido" to "bakery@test.com",
    "오이도" to "bakery@test.com",
    "cafe" to "cafe@siheung.test",
    "baegot" to "cafe@siheung.test",
    "배곧" to "cafe@siheung.test",
    "bunsik" to "bunsik@siheung.test",
    "정왕" to "bunsik@siheung.test",
    "dosirak" to "dosirak@siheung.test",
    "은행" to "dosirak@siheung.test",
    "mart" to "mart@siheung.test",
    "목감" to "mart@siheung.test",
)

@Composable
fun LoginScreen(
    appModel: AppViewModel,
    onLoginSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var debugInput by remember { mutableStateOf("") }
    var loadingType by remember { mutableStateOf<SellerLoginType?>(null) }

    LaunchedEffect(Unit) {
        if (session.isLoggedIn()) {
            onLoginSuccess()
        }
    }

    fun saveLoginData(loginData: LoginData) {
        if (!loginData.member.role.equals("SELLER", ignoreCase = true)) {
            session.clear()
            context.toast("판매자 계정으로 로그인해주세요.", Toast.LENGTH_LONG)
            return
        }
        session.memberId = loginData.member.memberId
        session.nickname = loginData.member.nickname
        session.accessToken = loginData.accessToken
        session.refreshToken = loginData.refreshToken
        onLoginSuccess()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = "🏪", fontSize = 60.sp)
            Text(
                text = "득템시루 사장님",
                style = MaterialTheme.typography.displaySmall,
                color = palette.primary,
            )
            Text(
                text = "마감 임박 상품 등록부터\n주문 수락·픽업 확인·정산까지 한 번에",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textSub,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (BuildConfig.DEBUG) {
                SiruCard(modifier = Modifier.fillMaxWidth()) {
                    Text("디버그 로그인", style = MaterialTheme.typography.titleSmall, color = palette.text)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = debugInput,
                        onValueChange = { debugInput = it },
                        enabled = loadingType == null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text("mock / bakery / cafe / 이메일") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SiruOutlinedButton(
                        text = if (loadingType == SellerLoginType.DEBUG) "디버그 로그인 중..." else "디버그 로그인",
                        enabled = loadingType == null,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val id = debugInput.trim()
                            if (id.isBlank()) {
                                context.toast("디버그 ID 또는 판매자 이메일을 입력해주세요")
                                return@SiruOutlinedButton
                            }
                            if (id == "mock") {
                                session.isMockSession = true
                                session.memberId = 1L
                                session.nickname = "남산 베이커리"
                                session.accessToken = "mock-access-token"
                                session.refreshToken = "mock-refresh-token"
                                onLoginSuccess()
                                return@SiruOutlinedButton
                            }
                            session.isMockSession = false
                            loadingType = SellerLoginType.DEBUG
                            val resolvedEmail = debugSellerEmails[id.lowercase(Locale.ROOT)] ?: id
                            scope.launch {
                                runCatching {
                                    appModel.debugLogin(DebugLoginRequest(email = resolvedEmail))
                                }.onSuccess { response ->
                                    val data = response.data
                                    if (data != null) saveLoginData(data)
                                    else context.toast("디버그 로그인 응답이 올바르지 않습니다.", Toast.LENGTH_LONG)
                                }.onFailure {
                                    context.toast("디버그 로그인 서버 연결에 실패했습니다.", Toast.LENGTH_LONG)
                                }
                                loadingType = null
                            }
                        },
                    )
                }
            }

            SiruPrimaryButton(
                text = if (loadingType == SellerLoginType.KAKAO) "카카오 로그인 중..." else "카카오로 시작하기",
                enabled = loadingType == null,
                containerColor = Color(0xFFFEE500),
                contentColor = Color(0xFF191919),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    loadingType = SellerLoginType.KAKAO
                    context.loginWithKakao(
                        onToken = { token ->
                            scope.launch {
                                runCatching {
                                    appModel.kakaoLogin(KakaoLoginRequest(kakaoAccessToken = token, role = "SELLER"))
                                }.onSuccess { response ->
                                    val data = response.data
                                    if (data != null) saveLoginData(data)
                                    else context.toast("로그인 응답이 올바르지 않습니다.", Toast.LENGTH_LONG)
                                }.onFailure { error ->
                                    context.toast("서버 연결에 실패했습니다: ${error.message}", Toast.LENGTH_LONG)
                                }
                                loadingType = null
                            }
                        },
                        onError = { error ->
                            if (!error.isKakaoLoginCancelled()) {
                                context.toast("카카오 로그인 실패: ${error.message}")
                            }
                            loadingType = null
                        },
                    )
                },
            )
        }
    }
}
