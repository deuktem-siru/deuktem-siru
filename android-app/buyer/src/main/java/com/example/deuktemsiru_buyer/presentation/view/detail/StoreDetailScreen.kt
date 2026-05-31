package com.example.deuktemsiru_buyer.presentation.view.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruFloatingActionBar
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruStatusBadge
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_buyer.R
import com.example.deuktemsiru_buyer.data.repository.appSession
import com.example.deuktemsiru_buyer.domain.model.CartItem
import com.example.deuktemsiru_buyer.domain.model.CartManager
import com.example.deuktemsiru_buyer.domain.model.MenuItem
import com.example.deuktemsiru_buyer.domain.model.Result
import com.example.deuktemsiru_buyer.domain.model.Store
import com.example.deuktemsiru_buyer.data.repository.CartRepository
import com.example.deuktemsiru_buyer.data.repository.RemoteStoreRepository
import com.example.deuktemsiru_buyer.presentation.widget.MenuSelectionCard
import com.example.deuktemsiru_buyer.presentation.widget.rememberCountdownLabel
import com.example.deuktemsiru_buyer.util.formatPrice
import com.example.deuktemsiru_buyer.util.toHourMinute
import kotlinx.coroutines.launch

@Composable
fun StoreDetailScreen(
    storeId: Long,
    storeRepository: RemoteStoreRepository,
    cartRepository: CartRepository,
    onBack: () -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToPayment: (storeId: Long, menuId: Long, totalPrice: Int) -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var store by remember { mutableStateOf<Store?>(null) }
    var loading by remember { mutableStateOf(true) }
    var selectedMenuId by remember { mutableLongStateOf(0L) }
    var isWishlisted by remember { mutableStateOf(false) }
    var cartLoading by remember { mutableStateOf(false) }
    var cartCount by remember { mutableIntStateOf(CartManager.totalCount) }
    var replaceCartTarget by remember { mutableStateOf<Pair<Store, CartItem>?>(null) }

    LaunchedEffect(storeId) {
        if (storeId <= 0L) {
            onBack()
            return@LaunchedEffect
        }
        loading = true
        when (val result = storeRepository.getStore(storeId)) {
            is Result.Success -> {
                store = result.data
                isWishlisted = result.data.isWishlisted
                selectedMenuId = result.data.menus.firstOrNull { !it.isSoldOut }?.id ?: 0L
            }
            is Result.Error -> {
                snackbarHostState.showSnackbar("가게 정보를 불러오지 못했어요.")
                onBack()
            }
        }
        loading = false
    }

    suspend fun addSyncedToCart(currentStore: Store, item: CartItem) {
        cartLoading = true
        try {
            if (session.isLoggedIn()) {
                val synced = cartRepository.addProduct(item.menuId)
                if (!synced) {
                    snackbarHostState.showSnackbar("서버 장바구니 동기화에 실패했어요.")
                    return
                }
            }
            CartManager.add(
                currentStore.id,
                currentStore.name,
                currentStore.emoji,
                currentStore.latitude,
                currentStore.longitude,
                item,
            )
            cartCount = CartManager.totalCount
            val res = snackbarHostState.showSnackbar(
                message = "${item.menuName}을(를) 장바구니에 담았어요",
                actionLabel = "보기",
            )
            if (res == SnackbarResult.ActionPerformed) {
                onNavigateToCart()
            }
        } finally {
            cartLoading = false
        }
    }

    fun toggleWishlist(currentStore: Store) {
        if (!session.isLoggedIn()) return
        scope.launch {
            when (val res = storeRepository.toggleWishlist(currentStore.id)) {
                is Result.Success -> {
                    isWishlisted = res.data
                    snackbarHostState.showSnackbar(
                        if (isWishlisted) "찜 목록에 추가했어요" else "찜 목록에서 제거했어요",
                    )
                }
                is Result.Error -> snackbarHostState.showSnackbar("찜 처리 중 오류가 발생했어요.")
            }
        }
    }

    val currentStore = store
    val timerLabel = rememberCountdownLabel((currentStore?.minutesUntilClose ?: 0) * 60L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SiruTopBar(
                title = currentStore?.name ?: "가게 상세",
                onBack = onBack,
                actions = {
                    if (currentStore != null) {
                        IconButton(onClick = { toggleWishlist(currentStore) }) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "찜하기",
                                tint = if (isWishlisted) palette.dangerFixed else palette.text,
                            )
                        }
                        IconButton(onClick = {
                            val shareText = "득템시루에서 ${currentStore.name}를 확인해보세요! (storeId=$storeId)"
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("가게 공유", shareText))
                            scope.launch { snackbarHostState.showSnackbar("링크가 복사되었어요.") }
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "공유", tint = palette.text)
                        }
                    }
                },
            )

            if (loading || currentStore == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        SiruCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(text = currentStore.emoji, fontSize = 40.sp)
                                SiruStatusBadge(
                                    text = "마감까지 $timerLabel",
                                    backgroundColor = palette.warningLight,
                                    contentColor = palette.warning,
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = currentStore.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.text,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "★ %.1f  ·  도보 %d분".format(currentStore.rating, currentStore.walkingMinutes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSub,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            StoreInfoLine("픽업", pickupRangeLabel(currentStore.menus))
                            StoreInfoLine("주소", currentStore.address)
                            StoreInfoLine("전화", currentStore.phone)
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.menu_section_title, currentStore.menus.size),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text,
                        )
                    }

                    items(currentStore.menus, key = { it.id }) { menu ->
                        MenuSelectionCard(
                            menu = menu,
                            selected = menu.id == selectedMenuId,
                            onClick = {
                                if (menu.isSoldOut) {
                                    scope.launch { snackbarHostState.showSnackbar("품절된 메뉴예요.") }
                                } else {
                                    selectedMenuId = menu.id
                                }
                            },
                        )
                    }
                }
            }
        }

        if (currentStore != null) {
            val selectedMenu = currentStore.menus.firstOrNull { it.id == selectedMenuId && !it.isSoldOut }
                ?: currentStore.menus.firstOrNull { !it.isSoldOut }
            val allSoldOut = currentStore.menus.all { it.isSoldOut }

            SiruFloatingActionBar(modifier = Modifier.align(Alignment.BottomCenter)) {
                IconButton(onClick = { toggleWishlist(currentStore) }) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "찜하기",
                        tint = if (isWishlisted) palette.dangerFixed else palette.textSub,
                    )
                }
                Box {
                    IconButton(
                        enabled = !cartLoading,
                        onClick = {
                            val menu = selectedMenu ?: run {
                                scope.launch { snackbarHostState.showSnackbar("담을 수 있는 메뉴가 없어요.") }
                                return@IconButton
                            }
                            val item = CartItem(
                                menuId = menu.id,
                                menuName = menu.name,
                                emoji = menu.emoji,
                                originalPrice = menu.originalPrice,
                                discountedPrice = menu.discountedPrice,
                                pickupStart = menu.pickupStart,
                                pickupEnd = menu.pickupEnd,
                            )
                            if (CartManager.storeId != 0L && CartManager.storeId != currentStore.id) {
                                replaceCartTarget = currentStore to item
                            } else {
                                scope.launch { addSyncedToCart(currentStore, item) }
                            }
                        },
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = "장바구니 담기", tint = palette.text)
                    }
                    if (cartCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .background(palette.primaryFixed, CircleShape)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = if (cartCount > 9) "9+" else cartCount.toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                SiruPrimaryButton(
                    text = if (allSoldOut) {
                        "알림 신청"
                    } else {
                        "${(selectedMenu?.discountedPrice ?: currentStore.discountedPrice).formatPrice()} 예약하기"
                    },
                    containerColor = if (allSoldOut) palette.textMuted else palette.primaryFixed,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (allSoldOut) {
                            scope.launch {
                                snackbarHostState.showSnackbar("다음 입고 시 알림을 보내드릴게요!")
                            }
                        } else {
                            val menu = selectedMenu ?: return@SiruPrimaryButton
                            onNavigateToPayment(currentStore.id, menu.id, menu.discountedPrice)
                        }
                    },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp),
        )
    }

    replaceCartTarget?.let { (targetStore, item) ->
        AlertDialog(
            onDismissRequest = { replaceCartTarget = null },
            title = { Text("다른 가게 메뉴가 있어요") },
            text = {
                Text("장바구니에 ${CartManager.storeName}의 메뉴가 담겨있어요.\n비우고 ${targetStore.name} 메뉴를 담을까요?")
            },
            confirmButton = {
                TextButton(onClick = {
                    replaceCartTarget = null
                    scope.launch {
                        cartRepository.clearServerCart()
                        CartManager.clear()
                        addSyncedToCart(targetStore, item)
                    }
                }) { Text("비우고 담기") }
            },
            dismissButton = {
                TextButton(onClick = { replaceCartTarget = null }) { Text("취소") }
            },
        )
    }
}

@Composable
private fun StoreInfoLine(label: String, value: String) {
    val palette = SiruTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
            modifier = Modifier.width(44.dp),
        )
        Text(
            text = value.ifBlank { "정보 없음" },
            style = MaterialTheme.typography.bodySmall,
            color = palette.text,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun pickupRangeLabel(menus: List<MenuItem>): String {
    val start = menus.mapNotNull { it.pickupStart.takeIf(String::isNotBlank) }.minOrNull()
    val end = menus.mapNotNull { it.pickupEnd.takeIf(String::isNotBlank) }.maxOrNull()
    return if (start != null && end != null) "${start.toHourMinute()} - ${end.toHourMinute()}"
    else "시간 확인 중"
}
