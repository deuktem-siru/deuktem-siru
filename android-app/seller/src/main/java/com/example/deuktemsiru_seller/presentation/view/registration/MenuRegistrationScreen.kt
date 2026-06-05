package com.example.deuktemsiru_seller.presentation.view.registration

import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.data.repository.appSession
import com.example.deuktemsiru_seller.domain.product.PickupTimeState
import com.example.deuktemsiru_seller.domain.product.discountPrice
import com.example.deuktemsiru_seller.presentation.widget.PickupTimeEditor
import com.example.deuktemsiru_seller.presentation.widget.QuantityStepper
import com.example.deuktemsiru_seller.util.toWon
import com.example.deuktemsiru_seller.util.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

@Composable
fun MenuRegistrationScreen(
    menuOnlyMode: Boolean,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    val totalSteps = if (menuOnlyMode) 1 else 4
    var currentStep by remember { mutableIntStateOf(1) }

    var menuName by remember { mutableStateOf("") }
    var originalPriceText by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("") }
    var costPriceText by remember { mutableStateOf("") }
    var allergyInfo by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var discountRateText by remember { mutableStateOf("50") }
    var quantity by remember { mutableIntStateOf(5) }
    var pickupTime by remember { mutableStateOf(PickupTimeState()) }
    var submitting by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) selectedImageUri = uri
    }

    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = selectedImageUri) {
        val uri = selectedImageUri
        value = if (uri == null) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)?.asImageBitmap()
            }.getOrNull()
        }
    }

    fun readImagePart(uri: Uri?): MultipartBody.Part? {
        if (uri == null) return null
        val mime = context.contentResolver.getType(uri) ?: "image/*"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val filename = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null }
            ?: "menu-image"
        return MultipartBody.Part.createFormData("image", filename, bytes.toRequestBody(mime.toMediaTypeOrNull()))
    }

    val originalPrice = originalPriceText.toIntOrNull() ?: 0
    val discountRate = discountRateText.toIntOrNull() ?: 0
    val discounted = discountPrice(originalPrice, discountRate)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SiruTopBar(
            title = if (menuOnlyMode) "새 메뉴 만들기" else "마감 메뉴 등록 ($currentStep/$totalSteps)",
            onBack = { if (currentStep > 1) currentStep-- else onBack() },
        )
        if (!menuOnlyMode) {
            LinearProgressIndicator(
                progress = { currentStep / totalSteps.toFloat() },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = palette.primaryFixed,
                trackColor = palette.borderLight,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (currentStep) {
                1 -> {
                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Text("메뉴 사진 (선택)", style = MaterialTheme.typography.titleSmall, color = palette.text)
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.background)
                                .clickable { imagePicker.launch("image/*") },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap!!,
                                    contentDescription = "메뉴 사진",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Text("사진을 탭하여 선택하세요", color = palette.textMuted)
                            }
                        }
                    }

                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = menuName,
                            onValueChange = { menuName = it },
                            label = { Text("메뉴명") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = originalPriceText,
                            onValueChange = { originalPriceText = it.filter(Char::isDigit) },
                            label = { Text("정상가 (원)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = emoji,
                            onValueChange = { emoji = it },
                            label = { Text("대표 이모지 (선택)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = costPriceText,
                            onValueChange = { costPriceText = it.filter(Char::isDigit) },
                            label = { Text("원가 (선택)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = allergyInfo,
                            onValueChange = { allergyInfo = it },
                            label = { Text("알레르기 정보 (선택)") },
                            placeholder = { Text("예: 밀, 유제품, 달걀") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (menuName.isBlank() || originalPrice <= 0) "메뉴 정보를 입력해주세요"
                            else "$menuName  ·  ${originalPrice.toWon()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primary,
                        )
                    }
                }

                2 -> {
                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Text("할인율 선택", style = MaterialTheme.typography.titleMedium, color = palette.text)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 50, 60, 70).forEach { preset ->
                                val active = discountRate == preset
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { discountRateText = preset.toString() },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) palette.primaryFixed else palette.background,
                                ) {
                                    Text(
                                        text = "$preset%",
                                        color = if (active) Color.White else palette.textSub,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = discountRateText,
                            onValueChange = { discountRateText = it.filter(Char::isDigit).take(2) },
                            label = { Text("할인율 (1~99%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("정상가: ${originalPrice.toWon()}", color = palette.textSub)
                        Text("마감 할인가: ${discounted.toWon()}", color = palette.primary, fontWeight = FontWeight.Bold)
                        Text("고객 절약액: ${(originalPrice - discounted).coerceAtLeast(0).toWon()}", color = palette.success)
                    }
                }

                3 -> {
                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("판매 수량", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            QuantityStepper(quantity = quantity, onQuantityChange = { quantity = it })
                        }
                    }
                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Text("픽업 시간", style = MaterialTheme.typography.titleMedium, color = palette.text)
                        Spacer(modifier = Modifier.height(10.dp))
                        PickupTimeEditor(
                            pickupTime = pickupTime,
                            onUpdate = { pickupTime = it },
                            minDurationMinutes = 30,
                        )
                    }
                }

                else -> {
                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Text(session.nickname.ifBlank { "내 가게" }, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(menuName, style = MaterialTheme.typography.titleLarge, color = palette.text)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "${discounted.toWon()} (${discountRate}% 할인)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "정상가 ${originalPrice.toWon()} · 잔여 ${quantity}개 · 픽업 ${pickupTime.startLabel} – ${pickupTime.endLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSub,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            val buttonLabel = when {
                submitting -> "등록 중..."
                currentStep < totalSteps -> "다음 ($currentStep/$totalSteps)"
                menuOnlyMode -> "메뉴 등록"
                else -> "등록하기"
            }
            SiruPrimaryButton(
                text = buttonLabel,
                enabled = !submitting,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (currentStep == 1) {
                        if (menuName.trim().isBlank()) {
                            context.toast("메뉴명을 입력해주세요")
                            return@SiruPrimaryButton
                        }
                        if (originalPrice <= 0) {
                            context.toast("정상가를 입력해주세요")
                            return@SiruPrimaryButton
                        }
                    }
                    if (currentStep == 2 && discountRate !in 1..99) {
                        context.toast("1~99 사이의 할인율을 입력해주세요")
                        return@SiruPrimaryButton
                    }
                    if (currentStep < totalSteps) {
                        currentStep++
                        return@SiruPrimaryButton
                    }
                    if (!session.isLoggedIn()) {
                        context.toast("로그인이 필요해요.")
                        return@SiruPrimaryButton
                    }
                    submitting = true
                    scope.launch {
                        try {
                            val textPlain = "text/plain".toMediaType()
                            RetrofitClient.api.addMenuWithImage(
                                sellerId = RetrofitClient.memberId,
                                name = menuName.trim().toRequestBody(textPlain),
                                originalPrice = originalPrice.toString().toRequestBody(textPlain),
                                description = null,
                                allergenInfo = allergyInfo.trim().takeIf { it.isNotBlank() }?.toRequestBody(textPlain),
                                image = readImagePart(selectedImageUri),
                            )
                            context.toast("메뉴가 등록됐어요! 판매 상품으로 등록해보세요.", Toast.LENGTH_LONG)
                            onDone()
                        } catch (_: Exception) {
                            context.toast("등록에 실패했어요.")
                            submitting = false
                        }
                    }
                },
            )
        }
    }
}
