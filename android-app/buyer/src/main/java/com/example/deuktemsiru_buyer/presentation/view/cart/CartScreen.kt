package com.example.deuktemsiru_buyer.presentation.view.cart

import android.location.Location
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.deuktemsiru.common.ui.SiruEmptyState
import com.deuktemsiru.common.ui.SiruFloatingActionBar
import com.deuktemsiru.common.ui.SiruOutlinedButton
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_buyer.data.repository.appSession
import com.example.deuktemsiru_buyer.domain.model.CartItem
import com.example.deuktemsiru_buyer.domain.model.CartManager
import com.example.deuktemsiru_buyer.data.repository.CartRepository
import com.example.deuktemsiru_buyer.util.formatDistanceMeters
import com.example.deuktemsiru_buyer.util.formatPrice
import com.example.deuktemsiru_buyer.util.getCurrentLocation
import kotlinx.coroutines.launch

@Composable
fun CartScreen(
    cartRepository: CartRepository,
    onBack: () -> Unit,
    onAddMore: (Long) -> Unit,
    onCheckout: (storeId: Long, totalPrice: Int) -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    var version by remember { mutableIntStateOf(0) }
    var selectedIds by remember { mutableStateOf(CartManager.items.map { it.menuId }.toSet()) }
    var distanceLabel by remember { mutableStateOf("위치 확인 중...") }

    val items = remember(version) { CartManager.items.map { it.copy() } }
    val allSelected = items.isNotEmpty() && items.all { it.menuId in selectedIds }

    fun refreshDistance() {
        val lat = CartManager.storeLat
        val lng = CartManager.storeLng
        if (lat == 0.0 || lng == 0.0) {
            distanceLabel = "위치 정보 없음"
            return
        }
        context.getCurrentLocation(
            onMissingPermission = { distanceLabel = "위치 권한 없음" },
            onUnavailable = { distanceLabel = "위치 확인 불가" },
            onLocation = { userLoc ->
                val results = FloatArray(1)
                Location.distanceBetween(userLoc.latitude, userLoc.longitude, lat, lng, results)
                distanceLabel = "가게까지 ${formatDistanceMeters(results[0].toInt())}"
            },
        )
    }

    LaunchedEffect(Unit) {
        if (session.isLoggedIn()) {
            cartRepository.loadServerCart()
            version++
            selectedIds = CartManager.items.map { it.menuId }.toSet()
        }
        refreshDistance()
    }

    fun syncCart(action: suspend () -> Boolean, onSuccess: () -> Unit) {
        scope.launch {
            if (action()) {
                onSuccess()
                version++
                selectedIds = selectedIds.intersect(CartManager.items.map { it.menuId }.toSet())
            }
        }
    }

    val totalPrice = remember(version) { CartManager.totalPrice }
    val totalCount = remember(version) { CartManager.totalCount }
    val carbonLabel = remember(totalCount) {
        val grams = totalCount * 1200L
        if (grams >= 1000) "약 %.1fkg CO₂".format(grams / 1000.0) else "약 ${grams}g CO₂"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SiruTopBar(title = "장바구니", onBack = onBack)

            if (items.isEmpty()) {
                SiruEmptyState(
                    emoji = "🛒",
                    title = "장바구니가 비어있어요",
                    body = "가게에서 마음에 드는 마감 할인 메뉴를 담아보세요.",
                    actionLabel = "가게 둘러보기",
                    onAction = onBack,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) items.map { it.menuId }.toSet() else emptySet()
                            },
                            colors = CheckboxDefaults.colors(checkedColor = palette.primaryFixed),
                        )
                        Text(
                            text = if (allSelected) "선택 해제" else "전체 선택",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.text,
                        )
                    }
                    TextButton(
                        enabled = selectedIds.isNotEmpty(),
                        onClick = {
                            scope.launch {
                                selectedIds.toList().forEach { id ->
                                    if (cartRepository.removeProduct(id)) CartManager.remove(id)
                                }
                                selectedIds = emptySet()
                                version++
                            }
                        },
                    ) {
                        Text("선택 삭제", color = palette.danger)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        SiruCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = CartManager.storeEmoji.ifBlank { "🛍️" }, fontSize = 24.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = CartManager.storeName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.text,
                                    )
                                    Text(
                                        text = "$distanceLabel · $carbonLabel 절감",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.siruGreen,
                                    )
                                }
                            }
                        }
                    }

                    items(items, key = { it.menuId }) { item ->
                        CartItemRow(
                            item = item,
                            checked = item.menuId in selectedIds,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) selectedIds + item.menuId else selectedIds - item.menuId
                            },
                            onIncrease = {
                                syncCart({ cartRepository.setQuantity(item.menuId, item.quantity + 1) }) {
                                    CartManager.increaseQuantity(item.menuId)
                                }
                            },
                            onDecrease = {
                                val nextQty = item.quantity - 1
                                syncCart({
                                    if (nextQty <= 0) cartRepository.removeProduct(item.menuId)
                                    else cartRepository.setQuantity(item.menuId, nextQty)
                                }) {
                                    CartManager.decreaseQuantity(item.menuId)
                                }
                            },
                            onDelete = {
                                syncCart({ cartRepository.removeProduct(item.menuId) }) {
                                    CartManager.remove(item.menuId)
                                }
                            },
                        )
                    }

                    item {
                        SiruOutlinedButton(
                            text = "+ 메뉴 더 담기",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onAddMore(CartManager.storeId) },
                        )
                    }

                    item {
                        SiruCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("상품 금액", style = MaterialTheme.typography.bodyMedium, color = palette.textSub)
                                Text(totalPrice.formatPrice(), style = MaterialTheme.typography.bodyMedium, color = palette.text)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.borderLight)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("총 결제 금액", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Text(
                                    totalPrice.formatPrice(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        SiruFloatingActionBar(modifier = Modifier.align(Alignment.BottomCenter)) {
            SiruPrimaryButton(
                text = if (items.isEmpty()) "장바구니가 비어있어요" else "${totalPrice.formatPrice()} 예약하기",
                enabled = items.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                onClick = { onCheckout(CartManager.storeId, totalPrice) },
            )
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = SiruTheme.palette
    SiruCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = palette.primaryFixed),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.emoji} ${item.menuName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.text,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = (item.discountedPrice * item.quantity).formatPrice(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "삭제", tint = palette.textMuted)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDecrease) {
                Icon(Icons.Default.Remove, contentDescription = "수량 감소", tint = palette.text)
            }
            Text(
                text = item.quantity.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = palette.text,
            )
            IconButton(onClick = onIncrease) {
                Icon(Icons.Default.Add, contentDescription = "수량 증가", tint = palette.text)
            }
        }
    }
}
