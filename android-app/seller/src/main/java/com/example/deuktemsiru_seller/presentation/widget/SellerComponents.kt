package com.example.deuktemsiru_seller.presentation.widget

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deuktemsiru.common.R as CommonR
import com.deuktemsiru.common.ui.SiruPalette
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_seller.domain.model.OrderStatus
import com.example.deuktemsiru_seller.domain.model.SaleStatus
import com.example.deuktemsiru_seller.domain.product.PickupTimeState
import com.example.deuktemsiru_seller.domain.sales.SalesEntry
import com.example.deuktemsiru_seller.util.rememberRemoteMenuImage
import com.example.deuktemsiru_seller.util.showTimePicker
import com.example.deuktemsiru_seller.util.toast
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class ComposeBadgeStyle(
    val text: String,
    val background: Color,
    val content: Color,
)

fun OrderStatus.composeBadge(palette: SiruPalette, fallback: String = apiValue): ComposeBadgeStyle = when (this) {
    OrderStatus.Pending -> ComposeBadgeStyle("신규 주문", palette.warningLight, palette.warning)
    OrderStatus.Confirmed -> ComposeBadgeStyle("준비 중", palette.successLight, palette.success)
    OrderStatus.PickedUp -> ComposeBadgeStyle("픽업 완료", palette.background, palette.textMuted)
    OrderStatus.Cancelled -> ComposeBadgeStyle("취소됨", palette.background, palette.textMuted)
    else -> ComposeBadgeStyle(fallback, palette.background, palette.textMuted)
}

fun SaleStatus.composeBadge(palette: SiruPalette, fallback: String = apiValue): ComposeBadgeStyle = when (this) {
    SaleStatus.Available -> ComposeBadgeStyle("● 판매중", palette.successLight, palette.success)
    SaleStatus.Paused -> ComposeBadgeStyle("● 판매중지", palette.warningLight, palette.warning)
    SaleStatus.SoldOut -> ComposeBadgeStyle("● 품절", palette.warningLight, palette.warning)
    SaleStatus.Expired -> ComposeBadgeStyle("종료", palette.background, palette.textMuted)
    else -> ComposeBadgeStyle(fallback, palette.background, palette.textMuted)
}

@Composable
fun MenuThumbnail(
    imageUrl: String?,
    emoji: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val palette = SiruTheme.palette
    val image by rememberRemoteMenuImage(imageUrl)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.background),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                bitmap = image!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(text = emoji, fontSize = (size.value * 0.52f).sp)
        }
    }
}

@Composable
fun QuantityStepper(
    quantity: Int,
    onQuantityChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minQty: Int = 1,
    maxQty: Int = 99,
) {
    val palette = SiruTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = palette.background,
        border = BorderStroke(1.dp, palette.borderLight),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            IconButton(
                enabled = quantity > minQty,
                onClick = { onQuantityChange((quantity - 1).coerceAtLeast(minQty)) },
            ) {
                Icon(Icons.Default.Remove, contentDescription = "수량 감소", tint = palette.text)
            }
            Text(
                text = "${quantity}개",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.text,
            )
            IconButton(
                enabled = quantity < maxQty,
                onClick = { onQuantityChange((quantity + 1).coerceAtMost(maxQty)) },
            ) {
                Icon(Icons.Default.Add, contentDescription = "수량 증가", tint = palette.text)
            }
        }
    }
}

@Composable
fun PickupTimeEditor(
    pickupTime: PickupTimeState,
    onUpdate: (PickupTimeState) -> Unit,
    minDurationMinutes: Int = 30,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = SiruTheme.palette
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TimePillButton(
                label = "픽업 시작",
                value = pickupTime.startLabel,
                modifier = Modifier.weight(1f),
                onClick = {
                    context.showTimePicker(pickupTime.startMinutes) { picked ->
                        val next = pickupTime.copy()
                        next.updateStart(picked, minDurationMinutes)
                        onUpdate(next)
                    }
                },
            )
            TimePillButton(
                label = "픽업 마감",
                value = pickupTime.endLabel,
                modifier = Modifier.weight(1f),
                onClick = {
                    context.showTimePicker(pickupTime.endMinutes) { picked ->
                        val next = pickupTime.copy()
                        if (!next.updateEnd(picked)) {
                            context.toast("픽업 종료 시간이 시작 시간보다 늦어야 해요.")
                        } else {
                            onUpdate(next)
                        }
                    }
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("+30분" to 30, "+1시간" to 60, "영업종료까지" to -1).forEach { (label, duration) ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            val next = pickupTime.copy()
                            if (duration > 0) {
                                next.setDuration(duration)
                            } else {
                                next.endMinutes = maxOf(next.startMinutes + minDurationMinutes, 21 * 60)
                                    .coerceAtMost(PickupTimeState.LAST_MINUTE_OF_DAY)
                            }
                            onUpdate(next)
                        },
                    shape = RoundedCornerShape(999.dp),
                    color = palette.primaryLight,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primaryDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimePillButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SiruTheme.palette
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = palette.background,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.text)
        }
    }
}

@Composable
fun SalesBarChart(
    entries: List<SalesEntry>,
    modifier: Modifier = Modifier,
) {
    val palette = SiruTheme.palette
    val density = LocalDensity.current
    val bold = LocalResources.current.getFont(CommonR.font.nanum_square_neo_bold)
    val regular = LocalResources.current.getFont(CommonR.font.nanum_square_neo_regular)
    Canvas(modifier = modifier.fillMaxWidth().height(180.dp)) {
        if (entries.isEmpty()) return@Canvas
        val labelTextSizePx = with(density) { 11.sp.toPx() }
        val labelAreaHeight = labelTextSizePx + with(density) { 8.dp.toPx() }
        val barAreaHeight = size.height - labelAreaHeight
        val maxVal = entries.maxOf { it.amount }.coerceAtLeast(1)
        val slotWidth = size.width / entries.size
        val barWidth = (slotWidth * 0.45f).coerceAtMost(with(density) { 40.dp.toPx() })
        val cornerPx = with(density) { 6.dp.toPx() }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = labelTextSizePx
        }

        entries.forEachIndexed { index, entry ->
            val centerX = slotWidth * index + slotWidth / 2f
            val rawHeight = (entry.amount.toFloat() / maxVal) * barAreaHeight * 0.88f
            val barHeight = if (entry.amount > 0) rawHeight.coerceAtLeast(cornerPx * 2f) else cornerPx * 2f
            val barColor = when {
                entry.amount <= 0 -> palette.border
                entry.highlighted -> palette.primary
                else -> palette.primaryLight
            }
            drawRoundRect(
                color = barColor,
                topLeft = Offset(centerX - barWidth / 2f, barAreaHeight - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
            )
            labelPaint.color = (if (entry.highlighted) palette.primary else palette.textMuted).toArgb()
            labelPaint.typeface = if (entry.highlighted) bold else regular
            drawContext.canvas.nativeCanvas.drawText(
                entry.label,
                centerX,
                size.height - with(density) { 2.dp.toPx() },
                labelPaint,
            )
        }
    }
}

@Composable
fun SalesPieChart(
    slices: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
) {
    val palette = SiruTheme.palette
    val colors = palette.chartColors
    if (slices.isEmpty()) return
    val bold = LocalResources.current.getFont(CommonR.font.nanum_square_neo_bold)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Canvas(modifier = Modifier.size(190.dp)) {
            val total = slices.sumOf { it.second }.toFloat().coerceAtLeast(1f)
            val radius = min(size.width, size.height) * 0.45f
            val topLeft = Offset(size.width / 2f - radius, size.height / 2f - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            var startAngle = -90f
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textAlign = Paint.Align.CENTER
                typeface = bold
                textSize = radius * 0.24f
            }
            slices.forEachIndexed { i, (_, value) ->
                val sweep = value / total * 360f
                drawArc(
                    color = colors[i % colors.size],
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
                val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
                val lx = (size.width / 2f + radius * 0.62f * cos(midRad)).toFloat()
                val ly = (size.height / 2f + radius * 0.62f * sin(midRad)).toFloat() + textPaint.textSize / 3f
                drawContext.canvas.nativeCanvas.drawText("%.0f%%".format(value / total * 100f), lx, ly, textPaint)
                startAngle += sweep
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            slices.forEachIndexed { i, (label, count) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors[i % colors.size]),
                    )
                    Text("$label · ${count}건", style = MaterialTheme.typography.bodySmall, color = palette.textSub)
                }
            }
        }
    }
}

@Composable
fun RadiusMapCanvas(
    storeName: String,
    radiusKm: Int,
    modifier: Modifier = Modifier,
) {
    val palette = SiruTheme.palette
    val density = LocalDensity.current
    val bold = LocalResources.current.getFont(CommonR.font.nanum_square_neo_bold)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val maxRadius = min(w, h) * 0.42f

        drawRect(color = Color(0xFFE8F0E9), size = size)

        val step = with(density) { 24.dp.toPx() }
        var x = 0f
        while (x < w) {
            drawLine(Color.White, Offset(x, 0f), Offset(x, h), strokeWidth = 3f)
            x += step
        }
        var y = 0f
        while (y < h) {
            drawLine(Color.White, Offset(0f, y), Offset(w, y), strokeWidth = 3f)
            y += step
        }

        val radiusPx = when (radiusKm) {
            3 -> maxRadius * 0.45f
            5 -> maxRadius * 0.7f
            else -> maxRadius
        }
        drawCircle(color = Color(0x332E7D32), radius = radiusPx, center = Offset(cx, cy))
        drawCircle(color = palette.success, radius = radiusPx, center = Offset(cx, cy), style = Stroke(width = 3f))

        val pinR = with(density) { 8.dp.toPx() }
        drawCircle(color = palette.success, radius = pinR, center = Offset(cx, cy))
        drawCircle(color = Color.White, radius = pinR * 0.4f, center = Offset(cx, cy))

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.success.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = bold
            textSize = with(density) { 12.sp.toPx() }
        }
        drawContext.canvas.nativeCanvas.drawText("${radiusKm}km", cx + radiusPx * 0.65f, cy - 6f, labelPaint)

        val storePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.text.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = bold
            textSize = with(density) { 11.sp.toPx() }
        }
        drawContext.canvas.nativeCanvas.drawText(storeName, cx, cy - pinR * 1.8f, storePaint)
    }
}
