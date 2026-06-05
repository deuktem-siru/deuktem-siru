package com.example.deuktemsiru_seller.presentation.view.order

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.domain.model.ConfirmPickupRequest
import com.example.deuktemsiru_seller.domain.model.OrderApiResponse
import com.example.deuktemsiru_seller.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_seller.util.toWon
import com.example.deuktemsiru_seller.util.toast
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import com.journeyapps.barcodescanner.DefaultDecoderFactory
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun PickupVerifyScreen(
    appModel: AppViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var codeInput by remember { mutableStateOf("") }
    var verifying by remember { mutableStateOf(false) }
    var scannerVisible by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var verifiedOrder by remember { mutableStateOf<Pair<OrderApiResponse, String>?>(null) }
    var completedOrder by remember { mutableStateOf<OrderApiResponse?>(null) }

    fun verifyCode(rawCode: String) {
        val code = rawCode.trim().uppercase(Locale.ROOT)
        if (code.isBlank()) {
            statusMessage = "픽업 코드를 입력해주세요" to false
            return
        }
        codeInput = code
        verifying = true
        verifiedOrder = null
        completedOrder = null
        statusMessage = null
        scope.launch {
            try {
                val order = appModel.verifyPickupCode(RetrofitClient.memberId, code).data
                if (order != null) {
                    verifiedOrder = order to code
                    statusMessage = "✓ 확인되었습니다" to true
                } else {
                    statusMessage = "✗ 미확인되었습니다" to false
                }
            } catch (_: Exception) {
                statusMessage = "✗ 픽업 코드를 찾을 수 없어요" to false
            } finally {
                verifying = false
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) scannerVisible = true
        else context.toast("카메라 권한이 필요해요")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SiruTopBar(title = "픽업 코드 확인", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SiruCard(modifier = Modifier.fillMaxWidth()) {
                Text("픽업 코드 입력 또는 QR 스캔", style = MaterialTheme.typography.titleMedium, color = palette.text)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase(Locale.ROOT) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("6자리 픽업 코드 입력") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SiruOutlinedButton(
                        text = if (scannerVisible) "스캐너 닫기" else "QR 스캔",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (scannerVisible) {
                                scannerVisible = false
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                scannerVisible = true
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                    )
                    SiruPrimaryButton(
                        text = if (verifying) "확인 중..." else "확인",
                        enabled = !verifying,
                        modifier = Modifier.weight(1f),
                        onClick = { verifyCode(codeInput) },
                    )
                }
            }

            if (scannerVisible) {
                EmbeddedQrScanner(
                    onScanned = { scanned ->
                        scannerVisible = false
                        verifyCode(scanned)
                    },
                )
            }

            statusMessage?.let { (message, success) ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (success) palette.success else palette.danger,
                )
            }

            verifiedOrder?.let { (order, code) ->
                SiruCard(modifier = Modifier.fillMaxWidth()) {
                    Text("주문 확인됨", style = MaterialTheme.typography.titleMedium, color = palette.success)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!order.customerName.isNullOrBlank()) {
                        Text("고객: ${order.customerName}", style = MaterialTheme.typography.bodyMedium, color = palette.textSub)
                    }
                    Text("주문번호: ${order.orderNumber ?: "#${order.id}"}", style = MaterialTheme.typography.bodyMedium, color = palette.text)
                    Text(
                        "상품: ${order.items.joinToString(", ") { "${it.emoji ?: "🍽️"} ${it.name} ${it.quantity}개" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSub,
                    )
                    Text("결제금액: ${order.totalAmount.toWon()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    SiruPrimaryButton(
                        text = "픽업 완료 처리",
                        containerColor = palette.siruGreenFixed,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                try {
                                    val done = appModel.confirmPickup(
                                        order.id,
                                        RetrofitClient.memberId,
                                        ConfirmPickupRequest(code),
                                    ).data
                                    verifiedOrder = null
                                    codeInput = ""
                                    completedOrder = done
                                    statusMessage = "픽업 완료 처리됐어요!" to true
                                } catch (_: Exception) {
                                    statusMessage = "완료 처리에 실패했어요" to false
                                }
                            }
                        },
                    )
                }
            }

            completedOrder?.let { order ->
                val firstItem = order.items.firstOrNull()
                SiruCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(firstItem?.emoji ?: "🛍️", fontSize = 32.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = firstItem?.let {
                                    if (order.items.size > 1) "${it.name} 외 ${order.items.size - 1}개" else it.name
                                } ?: (order.orderNumber ?: "#${order.id}"),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.text,
                            )
                            Text(order.totalAmount.toWon(), style = MaterialTheme.typography.bodyMedium, color = palette.success, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmbeddedQrScanner(
    onScanned: (String) -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var barcodeViewRef by remember { mutableStateOf<DecoratedBarcodeView?>(null) }

    DisposableEffect(lifecycle, barcodeViewRef) {
        val view = barcodeViewRef
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> view?.resume()
                Lifecycle.Event.ON_PAUSE -> view?.pause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            view?.pause()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(22.dp)),
    ) {
        AndroidView(
            factory = { ctx ->
                DecoratedBarcodeView(ctx).apply {
                    barcodeView.decoderFactory = DefaultDecoderFactory(listOf(BarcodeFormat.QR_CODE))
                    setStatusText("픽업 QR 코드를 화면 안에 맞춰주세요")
                    decodeSingle { result ->
                        val text = result.text
                        if (!text.isNullOrBlank()) {
                            pause()
                            onScanned(text)
                        }
                    }
                    resume()
                    barcodeViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
