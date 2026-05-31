package com.example.deuktemsiru_seller.presentation.view.sales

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
            "${targetDate.minusDays(6).format(fmt)} – ${targetDate.format(fmt)}"
        }
    }

    val summary = state.summary
    val topMenus = summary?.topMenus.orEmpty()
    val amounts = summary?.entries?.map { it.amount }.orEmpty()
    val insightText = when {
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
                    text = (summary?.total ?: 0).toWon(),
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

        SiruCard(modifier = Modifier.fillMaxWidth()) {
            Text("환경 기여", style = MaterialTheme.typography.titleMedium, color = palette.text)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("절감 폐기 ${summary?.orderCount ?: 0}개", style = MaterialTheme.typography.bodyLarge, color = palette.siruGreen, fontWeight = FontWeight.SemiBold)
                Text("탄소 ${(summary?.carbonSavedKg ?: 0f).toInt()}kg 절감", style = MaterialTheme.typography.bodyLarge, color = palette.siruGreen, fontWeight = FontWeight.SemiBold)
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
