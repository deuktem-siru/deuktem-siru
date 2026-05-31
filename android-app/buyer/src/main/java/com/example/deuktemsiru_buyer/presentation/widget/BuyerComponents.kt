package com.example.deuktemsiru_buyer.presentation.widget

import android.content.res.Configuration
import android.os.Bundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruStatusBadge
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_buyer.domain.model.MenuItem
import com.example.deuktemsiru_buyer.domain.model.OrderListItemResponse
import com.example.deuktemsiru_buyer.domain.model.Store
import com.example.deuktemsiru_buyer.domain.model.categoryToDisplay
import com.example.deuktemsiru_buyer.util.formatCountdownSeconds
import com.example.deuktemsiru_buyer.util.formatPrice
import com.example.deuktemsiru_buyer.util.generateQrBitmap
import com.example.deuktemsiru_buyer.util.orderStatusLabel
import com.example.deuktemsiru_buyer.util.toHourMinute
import com.google.android.gms.maps.MapView
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun StoreListCard(
    store: Store,
    onClick: () -> Unit,
    onWishlistClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SiruTheme.palette
    SiruCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.primaryLight),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = store.emoji, fontSize = 28.sp)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = store.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    SiruStatusBadge(
                        text = categoryToDisplay(store.category),
                        backgroundColor = palette.background,
                        contentColor = palette.textSub,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "%.1f".format(store.rating),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.text,
                        )
                    }
                    Text(
                        text = "도보 ${store.walkingMinutes}분",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                    Text(
                        text = when {
                            store.remainingItems <= 0 -> "품절"
                            store.minutesUntilClose < 0 -> "마감 미정"
                            store.minutesUntilClose == 0 -> "마감"
                            else -> "${store.minutesUntilClose}분 후 마감"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warning,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (store.discountRate > 0) {
                            Text(
                                text = "${store.discountRate}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.primary,
                            )
                        }
                        Text(
                            text = store.discountedPrice.formatPrice(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.text,
                        )
                        if (store.originalPrice > store.discountedPrice) {
                            Text(
                                text = store.originalPrice.formatPrice(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                textDecoration = TextDecoration.LineThrough,
                            )
                        }
                    }
                    SiruStatusBadge(
                        text = if (store.remainingItems in 1..3) "마지막 ${store.remainingItems}개" else "${store.remainingItems}개 남음",
                        backgroundColor = palette.primaryLight,
                        contentColor = palette.primaryDark,
                    )
                }
            }
            IconButton(onClick = onWishlistClick) {
                Icon(
                    imageVector = if (store.isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (store.isWishlisted) "찜 해제" else "찜하기",
                    tint = if (store.isWishlisted) palette.dangerFixed else palette.textMuted,
                )
            }
        }
    }
}

@Composable
fun MapStoreMiniCard(
    store: Store,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SiruTheme.palette
    SiruCard(
        modifier = modifier.width(248.dp),
        onClick = onClick,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.primaryLight),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = store.emoji, fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = store.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "★ %.1f · 도보 %d분".format(store.rating, store.walkingMinutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (store.discountRate > 0) {
                    Text(
                        text = "${store.discountRate}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primary,
                    )
                }
                Text(
                    text = store.discountedPrice.formatPrice(),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.text,
                )
            }
            SiruStatusBadge(
                text = if (store.remainingItems in 1..3) "마지막 ${store.remainingItems}개" else "${store.remainingItems}개 남음",
                backgroundColor = palette.primaryLight,
                contentColor = palette.primaryDark,
            )
        }
    }
}

@Composable
fun MenuSelectionCard(
    menu: MenuItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SiruTheme.palette
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected && !menu.isSoldOut) palette.primaryLight else palette.card,
        border = BorderStroke(
            width = if (selected && !menu.isSoldOut) 2.dp else 1.dp,
            color = if (selected && !menu.isSoldOut) palette.primary else palette.borderLight,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.background),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = menu.emoji, fontSize = 24.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = menu.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (menu.isSoldOut) palette.textMuted else palette.text,
                        textDecoration = if (menu.isSoldOut) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (menu.isSoldOut) {
                        Spacer(modifier = Modifier.width(6.dp))
                        SiruStatusBadge(
                            text = "매진",
                            backgroundColor = palette.dangerLight,
                            contentColor = palette.danger,
                        )
                    }
                }
                if (menu.pickupStart.isNotBlank() && menu.pickupEnd.isNotBlank()) {
                    Text(
                        text = "픽업 ${menu.pickupStart.toHourMinute()} ~ ${menu.pickupEnd.toHourMinute()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (menu.discountRate > 0) {
                        Text(
                            text = "${menu.discountRate}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primary,
                        )
                    }
                    Text(
                        text = menu.discountedPrice.formatPrice(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (menu.isSoldOut) palette.textMuted else palette.text,
                    )
                    if (menu.originalPrice > menu.discountedPrice) {
                        Text(
                            text = menu.originalPrice.formatPrice(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (menu.isSoldOut) "품절" else "잔여 ${menu.remainingItems}개",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (menu.isSoldOut) palette.danger else palette.textSub,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected && !menu.isSoldOut) palette.primaryFixed else palette.borderLight,
                        ),
                )
            }
        }
    }
}

@Composable
fun OrderHistoryCard(
    order: OrderListItemResponse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SiruTheme.palette
    val (badgeBg, badgeFg) = when (order.status) {
        "CONFIRMED", "READY" -> palette.successLight to palette.success
        "PENDING" -> palette.warningLight to palette.warning
        "CANCELLED" -> palette.dangerLight to palette.danger
        else -> palette.background to palette.textMuted
    }
    SiruCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = order.storeName,
                style = MaterialTheme.typography.titleMedium,
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            SiruStatusBadge(
                text = orderStatusLabel(order.status),
                backgroundColor = badgeBg,
                contentColor = badgeFg,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${order.createdAt.take(16).replace("T", " ")} · 상품 ${order.itemCount}개",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = order.totalPrice.formatPrice(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.text,
            )
            if (!order.pickupCode.isNullOrBlank()) {
                Text(
                    text = "픽업코드 ${order.pickupCode}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun QrCodeImage(
    code: String,
    size: Dp = 180.dp,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(code) { generateQrBitmap(code, size = 400) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "픽업 QR 코드",
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(8.dp),
        )
    }
}

@Composable
fun rememberCountdownLabel(totalSeconds: Long): String {
    var remaining by remember(totalSeconds) { mutableLongStateOf(totalSeconds.coerceAtLeast(0L)) }
    LaunchedEffect(totalSeconds) {
        remaining = totalSeconds.coerceAtLeast(0L)
        while (remaining > 0L) {
            delay(1_000L)
            remaining--
        }
    }
    return formatCountdownSeconds(remaining)
}

/**
 * Lifecycle-aware Google Maps MapView for Compose AndroidView integration.
 */
@Composable
fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val configuration = LocalConfiguration.current
    val mapView = remember(context, configuration) {
        val koConfig = Configuration(configuration).apply {
            setLocale(Locale.forLanguageTag("ko-KR"))
        }
        val koContext = context.createConfigurationContext(koConfig)
        MapView(koContext).apply { onCreate(Bundle()) }
    }
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
    return mapView
}
