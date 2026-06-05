package com.example.deuktemsiru_seller.presentation.view.product

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.deuktemsiru.core.CommerceCore
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.domain.model.MenuItemApiResponse
import com.example.deuktemsiru_seller.domain.model.SaleItemCreateRequest
import com.example.deuktemsiru_seller.domain.product.PickupTimeState
import com.example.deuktemsiru_seller.domain.product.discountPrice
import com.example.deuktemsiru_seller.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_seller.presentation.widget.MenuThumbnail
import com.example.deuktemsiru_seller.presentation.widget.PickupTimeEditor
import com.example.deuktemsiru_seller.presentation.widget.QuantityStepper
import com.example.deuktemsiru_seller.util.failureMessage
import com.example.deuktemsiru_seller.util.toWon
import com.example.deuktemsiru_seller.util.toast
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun ProductListingScreen(
    appModel: AppViewModel,
    onBack: () -> Unit,
    onCreateNewMenu: () -> Unit,
    onRegistered: () -> Unit,
) {
    val context = LocalContext.current
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(1) }
    var menus by remember { mutableStateOf<List<MenuItemApiResponse>>(emptyList()) }
    var selectedMenu by remember { mutableStateOf<MenuItemApiResponse?>(null) }
    var priceMode by remember { mutableStateOf("rate") }
    var discountRateText by remember { mutableStateOf("20") }
    var directPriceText by remember { mutableStateOf("") }
    var quantity by remember { mutableIntStateOf(5) }
    var pickupTime by remember { mutableStateOf(PickupTimeState()) }
    var submitting by remember { mutableStateOf(false) }
    var deleteMenuTarget by remember { mutableStateOf<MenuItemApiResponse?>(null) }

    fun loadMenus() {
        scope.launch {
            runCatching {
                menus = appModel.getMenus(RetrofitClient.memberId).data.orEmpty()
            }.onFailure {
                context.toast("메뉴를 불러올 수 없어요")
                onBack()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { loadMenus() }

    val selectedRate = discountRateText.toIntOrNull() ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SiruTopBar(
            title = "상품 등록 ($step/2)",
            onBack = { if (step > 1) step = 1 else onBack() },
        )
        LinearProgressIndicator(
            progress = { step / 2f },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = palette.primaryFixed,
            trackColor = palette.borderLight,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (step == 1) {
                Text("어떤 메뉴로 상품을 등록할까요?", style = MaterialTheme.typography.titleLarge, color = palette.text)
                if (menus.isEmpty()) {
                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Text("등록된 메뉴가 없어요. 먼저 메뉴를 추가해주세요.", color = palette.textSub)
                    }
                } else {
                    menus.forEach { menu ->
                        val isSelected = selectedMenu?.id == menu.id
                        SiruCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (isSelected) palette.primary else palette.borderLight,
                            containerColor = if (isSelected) palette.primaryLight else palette.card,
                            onClick = { selectedMenu = if (isSelected) null else menu },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MenuThumbnail(imageUrl = menu.imageUrl, emoji = menu.displayEmoji, size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(menu.name, style = MaterialTheme.typography.titleMedium, color = palette.text)
                                    Text(menu.originalPrice.toWon(), style = MaterialTheme.typography.bodySmall, color = palette.textSub)
                                }
                                IconButton(onClick = { deleteMenuTarget = menu }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "메뉴 삭제", tint = palette.textMuted)
                                }
                            }
                        }
                    }
                }
                SiruOutlinedButton(
                    text = "+ 새 메뉴 만들기",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onCreateNewMenu,
                )
            } else {
                val menu = selectedMenu
                if (menu != null) {
                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Text("${menu.displayEmoji} ${menu.name}", style = MaterialTheme.typography.titleLarge, color = palette.text)
                        Text("정상가 ${menu.originalPrice.toWon()}", style = MaterialTheme.typography.bodyMedium, color = palette.textSub)
                    }

                    SiruCard(modifier = Modifier.fillMaxWidth()) {
                        Text("가격 설정", style = MaterialTheme.typography.titleMedium, color = palette.text)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("rate" to "할인율(%)", "price" to "직접 입력").forEach { (mode, label) ->
                                val active = priceMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { priceMode = mode },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) palette.primaryFixed else palette.background,
                                    border = if (active) null else BorderStroke(1.dp, palette.borderLight),
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) Color.White else palette.textSub,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (priceMode == "rate") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(30, 50, 60, 70).forEach { preset ->
                                    val active = selectedRate == preset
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
                                            style = MaterialTheme.typography.labelMedium,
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
                            Spacer(modifier = Modifier.height(8.dp))
                            val computed = discountPrice(menu.originalPrice, selectedRate)
                            Text(
                                text = "할인가 ${computed.toWon()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary,
                            )
                        } else {
                            OutlinedTextField(
                                value = directPriceText,
                                onValueChange = { directPriceText = it.filter(Char::isDigit) },
                                label = { Text("마감 할인가 (원)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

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
                            minDurationMinutes = 60,
                        )
                    }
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
            if (step > 1) {
                SiruOutlinedButton(
                    text = "이전",
                    enabled = !submitting,
                    modifier = Modifier.weight(1f),
                    onClick = { step = 1 },
                )
            }
            SiruPrimaryButton(
                text = when {
                    step == 1 -> "다음"
                    submitting -> "등록 중..."
                    else -> "상품 등록"
                },
                enabled = !submitting,
                modifier = Modifier.weight(2f),
                onClick = {
                    if (step == 1) {
                        if (selectedMenu == null) context.toast("메뉴를 선택해주세요")
                        else step = 2
                        return@SiruPrimaryButton
                    }
                    val menu = selectedMenu ?: return@SiruPrimaryButton
                    if (priceMode == "rate" && selectedRate !in 1..99) {
                        context.toast("1~99 사이의 할인율을 입력해주세요")
                        return@SiruPrimaryButton
                    }
                    if (!pickupTime.isValid) {
                        context.toast("픽업 종료 시간이 시작 시간보다 늦어야 해요.")
                        return@SiruPrimaryButton
                    }
                    val resolvedPrice = if (priceMode == "rate") {
                        discountPrice(menu.originalPrice, selectedRate)
                    } else {
                        directPriceText.toIntOrNull()
                    }
                    if (resolvedPrice == null) {
                        context.toast("할인가를 입력해주세요")
                        return@SiruPrimaryButton
                    }
                    if (!CommerceCore.validPrice(menu.originalPrice, resolvedPrice)) {
                        context.toast("할인가는 정가보다 낮은 1원 이상이어야 해요.")
                        return@SiruPrimaryButton
                    }
                    submitting = true
                    scope.launch {
                        try {
                            val response = appModel.createSaleItem(
                                RetrofitClient.memberId,
                                SaleItemCreateRequest(
                                    menuItemId = menu.id,
                                    name = menu.name,
                                    discountPrice = resolvedPrice,
                                    discountRate = selectedRate.takeIf { priceMode == "rate" },
                                    originalPrice = menu.originalPrice,
                                    quantityTotal = quantity,
                                    pickupStart = pickupTime.startLabel,
                                    pickupEnd = pickupTime.endLabel,
                                    availableDate = LocalDate.now().toString(),
                                ),
                            )
                            if (response.code !in 200..299 || response.data == null) {
                                throw IllegalStateException(response.message)
                            }
                            context.toast("상품이 등록됐어요!")
                            onRegistered()
                        } catch (_: Exception) {
                            context.toast("등록에 실패했어요")
                            submitting = false
                        }
                    }
                },
            )
        }
    }

    deleteMenuTarget?.let { menu ->
        AlertDialog(
            onDismissRequest = { deleteMenuTarget = null },
            title = { Text("메뉴 삭제") },
            text = { Text("${menu.name}을(를) 삭제할까요?") },
            confirmButton = {
                TextButton(onClick = {
                    val target = menu
                    deleteMenuTarget = null
                    scope.launch {
                        runCatching { appModel.deleteMenu(target.id, RetrofitClient.memberId) }
                            .onSuccess {
                                if (selectedMenu?.id == target.id) selectedMenu = null
                                context.toast("메뉴가 삭제됐어요")
                                loadMenus()
                            }
                            .onFailure { context.toast(it.failureMessage("메뉴 삭제")) }
                    }
                }) { Text("삭제", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { deleteMenuTarget = null }) { Text("취소") }
            },
        )
    }
}
