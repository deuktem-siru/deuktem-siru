package com.example.deuktemsiru_seller.presentation.view.store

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.data.repository.appSession
import com.example.deuktemsiru_seller.domain.model.MenuItemApiResponse
import com.example.deuktemsiru_seller.domain.model.MenuItemUpdateRequest
import com.example.deuktemsiru_seller.domain.model.UpdateStoreRequest
import com.example.deuktemsiru_seller.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_seller.presentation.widget.MenuThumbnail
import com.example.deuktemsiru_seller.util.showTimePicker
import com.example.deuktemsiru_seller.util.toClockMinutes
import com.example.deuktemsiru_seller.util.toClockTime
import com.example.deuktemsiru_seller.util.toWon
import com.example.deuktemsiru_seller.util.toast
import kotlinx.coroutines.launch

@Composable
fun StoreScreen(
    appModel: AppViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var storeName by remember { mutableStateOf(session.nickname.ifBlank { "내 가게" }) }
    var category by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var closingTime by remember { mutableStateOf("21:00") }
    var editMode by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var menus by remember { mutableStateOf<List<MenuItemApiResponse>>(emptyList()) }
    var editingMenu by remember { mutableStateOf<MenuItemApiResponse?>(null) }
    var deletingMenu by remember { mutableStateOf<MenuItemApiResponse?>(null) }

    fun loadStoreAndMenus() {
        if (!session.isLoggedIn()) return
        scope.launch {
            runCatching {
                appModel.getMyStore(RetrofitClient.memberId).data?.let { store ->
                    storeName = store.name
                    category = store.category.orEmpty()
                    address = store.address.orEmpty()
                    phone = store.phone.orEmpty()
                    closingTime = store.closingTime.orEmpty()
                }
            }.onFailure { context.toast("가게 정보를 불러올 수 없어요.") }
            runCatching {
                menus = appModel.getMenus(RetrofitClient.memberId).data.orEmpty()
            }
        }
    }

    LaunchedEffect(Unit) { loadStoreAndMenus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SiruTopBar(
            title = "가게 관리",
            onBack = onBack,
            actions = {
                if (editMode) {
                    TextButton(
                        enabled = !saving,
                        onClick = {
                            if (address.trim().isEmpty()) {
                                context.toast("주소를 입력해주세요")
                                return@TextButton
                            }
                            saving = true
                            scope.launch {
                                runCatching {
                                    appModel.updateStore(
                                        RetrofitClient.memberId,
                                        UpdateStoreRequest(
                                            address = address.trim(),
                                            phone = phone.trim(),
                                            closingTime = closingTime,
                                        ),
                                    ).data?.let { updated ->
                                        storeName = updated.name
                                        address = updated.address.orEmpty()
                                        phone = updated.phone.orEmpty()
                                        closingTime = updated.closingTime.orEmpty()
                                    }
                                    editMode = false
                                    context.toast("가게 정보가 저장되었어요.")
                                }.onFailure {
                                    context.toast("저장에 실패했어요.")
                                }
                                saving = false
                            }
                        },
                    ) { Text("저장", color = palette.primary) }
                } else {
                    TextButton(onClick = { editMode = true }) {
                        Text("수정", color = palette.primary)
                    }
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SiruCard(modifier = Modifier.fillMaxWidth()) {
                Text("🏪 $storeName", style = MaterialTheme.typography.titleLarge, color = palette.text)
                Text(
                    "영업 중  •  ${categoryLabel(category)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.success,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    enabled = editMode,
                    label = { Text("주소") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    enabled = editMode,
                    label = { Text("전화번호") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = editMode) {
                            val minutes = closingTime.ifBlank { "21:00" }.toClockMinutes(defaultHour = 21)
                            context.showTimePicker(minutes) { closingTime = it.toClockTime() }
                        }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("영업 종료 시각", style = MaterialTheme.typography.bodyMedium, color = palette.textSub)
                    Text(
                        text = if (editMode) "${closingTime.ifBlank { "미설정" }} ▸" else closingTime.ifBlank { "미설정" },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (editMode) palette.primary else palette.text,
                    )
                }
            }

            SiruCard(modifier = Modifier.fillMaxWidth()) {
                Text("등록된 메뉴 (${menus.size})", style = MaterialTheme.typography.titleMedium, color = palette.text)
                Spacer(modifier = Modifier.height(10.dp))
                if (menus.isEmpty()) {
                    Text("등록된 메뉴가 없어요", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                } else {
                    menus.forEachIndexed { idx, menu ->
                        if (idx > 0) HorizontalDivider(color = palette.borderLight)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MenuThumbnail(imageUrl = menu.imageUrl, emoji = menu.displayEmoji, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(menu.name, style = MaterialTheme.typography.titleSmall, color = palette.text)
                                Text(menu.originalPrice.toWon(), style = MaterialTheme.typography.bodySmall, color = palette.textSub)
                            }
                            TextButton(onClick = { editingMenu = menu }) { Text("수정", color = palette.primary) }
                            TextButton(onClick = { deletingMenu = menu }) { Text("삭제", color = palette.danger) }
                        }
                    }
                }
            }
        }
    }

    editingMenu?.let { menu ->
        var nameInput by remember(menu.id) { mutableStateOf(menu.name) }
        var priceInput by remember(menu.id) { mutableStateOf(menu.originalPrice.toString()) }
        AlertDialog(
            onDismissRequest = { editingMenu = null },
            title = { Text(menu.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("메뉴명") }, singleLine = true)
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it.filter(Char::isDigit) },
                        label = { Text("정상가") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val req = MenuItemUpdateRequest(
                        name = nameInput.trim().ifBlank { menu.name },
                        originalPrice = priceInput.toIntOrNull() ?: menu.originalPrice,
                    )
                    editingMenu = null
                    scope.launch {
                        runCatching {
                            appModel.updateMenu(menu.id, RetrofitClient.memberId, req)
                            context.toast("메뉴가 수정됐어요.")
                            loadStoreAndMenus()
                        }.onFailure { context.toast("메뉴 수정에 실패했어요.") }
                    }
                }) { Text("저장") }
            },
            dismissButton = {
                TextButton(onClick = { editingMenu = null }) { Text("취소") }
            },
        )
    }

    deletingMenu?.let { menu ->
        AlertDialog(
            onDismissRequest = { deletingMenu = null },
            title = { Text("메뉴 삭제") },
            text = { Text("${menu.name}을(를) 삭제할까요?") },
            confirmButton = {
                TextButton(onClick = {
                    deletingMenu = null
                    scope.launch {
                        runCatching {
                            appModel.deleteMenu(menu.id, RetrofitClient.memberId)
                            context.toast("메뉴가 삭제됐어요")
                            loadStoreAndMenus()
                        }.onFailure { context.toast("메뉴 삭제에 실패했어요.") }
                    }
                }) { Text("삭제", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { deletingMenu = null }) { Text("취소") }
            },
        )
    }
}

private fun categoryLabel(category: String) = when (category.uppercase()) {
    "BAKERY" -> "베이커리"
    "RESTAURANT" -> "음식점"
    "CAFE" -> "카페"
    else -> category.ifBlank { "일반" }
}
