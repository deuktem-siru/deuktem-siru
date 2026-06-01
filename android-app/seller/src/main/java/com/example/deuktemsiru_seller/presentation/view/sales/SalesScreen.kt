package com.example.deuktemsiru_seller.presentation.view.sales

import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruStatusBadge
import com.deuktemsiru.common.ui.SiruTheme
import com.example.deuktemsiru_seller.data.repository.appSession
import com.example.deuktemsiru_seller.domain.model.SalesPeriod
import com.example.deuktemsiru_seller.domain.sales.offsetBy
import com.example.deuktemsiru_seller.presentation.viewmodel.SalesViewModel
import com.example.deuktemsiru_seller.presentation.widget.SalesBarChart
import com.example.deuktemsiru_seller.presentation.widget.SalesPieChart
import com.example.deuktemsiru_seller.util.isSellerAuthFailure
import com.example.deuktemsiru_seller.util.toWon
import com.example.deuktemsiru_seller.util.toast
import retrofit2.HttpException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
private fun ProfitInput(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.length <= 15 && input.all { it in '0'..'9' }) onChange(input)
        },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
    )
}

@Composable
fun SalesScreen(
    model: SalesViewModel,
    onAuthFailure: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val palette = SiruTheme.palette
    val state by model.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        if (session.isLoggedIn()) model.load()
    }

    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        if (error.isSellerAuthFailure()) {
            session.clear()
            context.toast("판매자 계정으로 다시 로그인해주세요.")
            onAuthFailure()
        } else if (error !is HttpException || error.code() != 404) {
            context.toast("데이터를 불러올 수 없어요.")
        }
        model.errorShown()
    }

    val targetDate = LocalDate.now().offsetBy(state.period, state.offset)
    val periodRangeLabel = when (state.period) {
        SalesPeriod.Day -> targetDate.format(DateTimeFormatter.ofPattern("yyyy.MM.dd"))
        SalesPeriod.Month -> "${targetDate.year}년 ${targetDate.monthValue}월"
        SalesPeriod.Week -> {
            val fmt = DateTimeFormatter.ofPattern("MM.dd")
            val monday = targetDate.with(java.time.DayOfWeek.MONDAY)
            "${monday.format(fmt)} – ${monday.plusDays(6).format(fmt)}"
        }
    }

    val summary = state.summary
    val topMenus = summary?.topMenus.orEmpty()
    val amounts = summary?.entries?.map { it.amount }.orEmpty()
    val insightText = when {
        summary == null -> if (state.loading) "매출을 불러오고 있어요." else "매출을 확인할 수 없어요."
        amounts.all { it == 0 } -> "💡 아직 판매 데이터가 없어요. 첫 번째 메뉴를 등록해보세요!"
        topMenus.isNotEmpty() -> "💡 ${topMenus.first().name}이(가) 가장 잘 팔려요. 재고를 충분히 준비해보세요!"
        else -> "💡 꾸준한 할인 메뉴 등록이 단골 고객을 만들어요!"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("매출 분석", style = MaterialTheme.typography.headlineSmall, color = palette.text)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                SalesPeriod.Day to "일간",
                SalesPeriod.Week to "주간",
                SalesPeriod.Month to "월간",
            ).forEach { (period, label) ->
                val selected = state.period == period
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { model.selectPeriod(period) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) palette.primaryFixed else palette.card,
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else palette.textMuted,
                        )
                    }
                }
            }
        }

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { if (session.isLoggedIn()) model.move(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "이전 기간", tint = palette.text)
                }
                Text(periodRangeLabel, style = MaterialTheme.typography.titleMedium, color = palette.text)
                IconButton(
                    enabled = state.offset > 0,
                    onClick = { if (session.isLoggedIn() && state.offset > 0) model.move(-1) },
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "다음 기간",
                        tint = if (state.offset > 0) palette.text else palette.border,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(state.period.title, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = summary?.total?.toWon() ?: "—",
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.text,
                )
                if (state.loading) {
                    CircularProgressIndicator(modifier = Modifier.height(18.dp).width(18.dp), strokeWidth = 2.dp)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            SalesBarChart(entries = summary?.entries.orEmpty())
        }

        if (summary != null) {
            SiruCard(modifier = Modifier.fillMaxWidth()) {
                val rate = summary.sellThrough?.let { "%.1f%%".format(it) } ?: "—"
                Text("재고 소진율  $rate", style = MaterialTheme.typography.titleMedium, color = palette.text)
                Text("픽업 ${summary.orderCount}건 · ${summary.pickedUpQuantity ?: "—"}개 / 등록 ${summary.listedQuantity ?: "—"}개",
                    color = palette.textMuted)
                Text("기간 내 재구매율  ${summary.repeatPercent?.let { "%.1f%%".format(it) } ?: "—"}")
                var details by remember(summary) { mutableStateOf(false) }
                TextButton(onClick = { details = !details }) {
                    Text(if (details) "분석 접기" else "시간별 판매 · 폐기 절감 · 플랫폼 손익 보기")
                }
                if (details) {
                    val units = summary.pickedUpQuantity ?: 0L
                    if (units > 0) {
                        Text("픽업 수량 비중 · 주문 시각 기준")
                        summary.hourlyUnits.forEachIndexed { hour, count ->
                            if (count > 0) Text("${hour}시  ${count}개  %.1f%%".format(count * 100.0 / units))
                        }
                        val prefs = remember { context.getSharedPreferences("waste", 0) }
                        val key = "${RetrofitClient.memberId}.${state.period}.${when (state.period) {
                            SalesPeriod.Day -> targetDate
                            SalesPeriod.Week -> targetDate.with(java.time.DayOfWeek.MONDAY)
                            SalesPeriod.Month -> targetDate.withDayOfMonth(1)
                        }}"
                        var confirmed by remember(key) { mutableStateOf(prefs.getString("$key.units", "").orEmpty()) }
                        var grams by remember(key) { mutableStateOf(prefs.getString("$key.grams", "").orEmpty()) }
                        var carbon by remember(key) { mutableStateOf(prefs.getString("$key.carbon", "").orEmpty()) }
                        Text("폐기 분석 입력은 이 기간에만 기기 저장 · 일·주·월 간 합산 없음")
                        ProfitInput("폐기 예정이었던 픽업 수량(개)", confirmed) {
                            confirmed = it
                            if (it.isEmpty() || it.toLong() <= units) prefs.edit().putString("$key.units", it).apply()
                        }
                        ProfitInput("평균 중량(g/개)", grams) {
                            grams = it
                            prefs.edit().putString("$key.grams", it).apply()
                        }
                        ProfitInput("추정 배출계수(gCO₂e/kg)", carbon) {
                            carbon = it
                            prefs.edit().putString("$key.carbon", it).apply()
                        }
                        val count = confirmed.toLongOrNull()
                        if (count != null && count > units) Text("픽업 수량 이하로 입력하세요.")
                        else if (count != null && grams.isNotEmpty()) {
                            val kg = count * grams.toDouble() / 1000
                            Text("추정 폐기 절감 %.3f kg".format(kg))
                            carbon.toDoubleOrNull()?.let { Text("추정 탄소 절감 %.3f kgCO₂e".format(kg * it / 1000)) }
                        }
                    }
                    Text("플랫폼 손익 모의 계산 · 이 매장 기준")
                    var subscription by remember { mutableStateOf("") }
                    var partner by remember { mutableStateOf("") }
                    var expense by remember { mutableStateOf("") }
                    ProfitInput("기간 구독료(원)", subscription) { subscription = it }
                    ProfitInput("지역 제휴 수입(원)", partner) { partner = it }
                    ProfitInput("결제·운영 비용 합계(원)", expense) { expense = it }
                    val net = summary.estimatedFee.toLong() + (subscription.toLongOrNull() ?: 0) +
                        (partner.toLongOrNull() ?: 0) - (expense.toLongOrNull() ?: 0)
                    Text("수수료 포함 예상 손익 %,d원".format(net))
                    if (summary.orderCount > 0) Text("주문당 %,d원".format(net / summary.orderCount))
                    Text("손익 모의 입력은 저장되지 않으며 실제 청구·지급은 없어요.")
                }
                Spacer(Modifier.height(16.dp))
                Text("추가 이익 계산", style = MaterialTheme.typography.titleMedium, color = palette.text)
                Text("추정 수수료(3%) ${summary.estimatedFee.toWon()} · 월 정산과 다를 수 있어요.",
                    style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                var cost by remember(periodRangeLabel) { mutableStateOf("") }
                var saved by remember(periodRangeLabel) { mutableStateOf("") }
                ProfitInput("추가 비용 합계(포장 등, 원)", cost) { cost = it }
                var lost by remember(periodRangeLabel) { mutableStateOf("") }
                ProfitInput("정상 판매 기회비용(원)", lost) { lost = it }
                ProfitInput("폐기 비용 절감 합계(원)", saved) { saved = it }
                Spacer(Modifier.height(8.dp))
                val profit = summary.extraProfit((cost.toLongOrNull() ?: 0L) + (lost.toLongOrNull() ?: 0L), saved.toLongOrNull() ?: 0L)
                Text("예상 추가 이익  ${"%,d".format(profit)}원", style = MaterialTheme.typography.titleMedium, color = palette.text)
                Text("픽업 매출 − 수수료 − 추가 비용 − 기회비용 + 절감액\n빈칸은 0원이며 입력값은 저장되지 않아요.",
                    style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            }
        }

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("잘 팔리는 메뉴 TOP 3", style = MaterialTheme.typography.titleMedium, color = palette.text)
                TextButton(onClick = model::toggleChart) {
                    Text(if (state.pieChart) "TOP 3 목록" else "파이차트", color = palette.primary)
                }
            }
            if (topMenus.isEmpty()) {
                Text("아직 판매 데이터가 없어요", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted, modifier = Modifier.padding(vertical = 12.dp))
            } else if (state.pieChart) {
                SalesPieChart(slices = topMenus.map { it.name to it.count })
            } else {
                topMenus.forEachIndexed { idx, menu ->
                    if (idx > 0) HorizontalDivider(color = palette.borderLight)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SiruStatusBadge(
                            text = "${idx + 1}",
                            backgroundColor = if (idx == 0) palette.primaryLight else palette.background,
                            contentColor = if (idx == 0) palette.primaryDark else palette.textMuted,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(menu.emoji ?: "🍽️", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(menu.name, style = MaterialTheme.typography.bodyMedium, color = palette.text, modifier = Modifier.weight(1f))
                        Text("${menu.count}건 판매", style = MaterialTheme.typography.bodySmall, color = palette.textSub)
                    }
                }
            }
        }

        SiruCard(modifier = Modifier.fillMaxWidth(), containerColor = palette.primaryLight) {
            Text(insightText, style = MaterialTheme.typography.bodyMedium, color = palette.primaryDark)
        }
    }
}
