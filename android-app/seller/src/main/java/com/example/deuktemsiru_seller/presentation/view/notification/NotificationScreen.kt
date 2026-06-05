package com.example.deuktemsiru_seller.presentation.view.notification

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.deuktemsiru.common.ui.SiruCard
import com.deuktemsiru.common.ui.SiruPrimaryButton
import com.deuktemsiru.common.ui.SiruTheme
import com.deuktemsiru.common.ui.SiruTopBar
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.data.repository.NotificationPreferences
import com.example.deuktemsiru_seller.data.repository.appSession
import com.example.deuktemsiru_seller.domain.model.NotificationApiResponse
import com.example.deuktemsiru_seller.domain.model.NotificationTarget
import com.example.deuktemsiru_seller.domain.model.SendNotificationRequest
import com.example.deuktemsiru_seller.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_seller.presentation.widget.RadiusMapCanvas
import com.example.deuktemsiru_seller.util.toast
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationScreen(
    appModel: AppViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val session = remember { context.appSession }
    val preferences = remember { NotificationPreferences(context) }
    val palette = SiruTheme.palette
    val scope = rememberCoroutineScope()

    val storeName = session.nickname.ifBlank { "내 가게" }
    var target by remember { mutableStateOf(NotificationTarget.Regular) }
    var radiusKm by remember { mutableIntStateOf(3) }
    var message by remember { mutableStateOf("") }
    var phrases by remember { mutableStateOf(preferences.loadPhrases().toList()) }
    var history by remember { mutableStateOf<List<NotificationApiResponse>>(emptyList()) }
    var showAddPhraseDialog by remember { mutableStateOf(false) }
    var showConfirmSend by remember { mutableStateOf(false) }

    fun loadHistory() {
        if (!session.isLoggedIn()) return
        scope.launch {
            runCatching {
                history = appModel.getNotifications(RetrofitClient.memberId).data.orEmpty()
            }
        }
    }

    LaunchedEffect(Unit) { loadHistory() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SiruTopBar(title = "단골 알림 발송", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    NotificationTarget.Regular to "⭐ 단골 손님",
                    NotificationTarget.Nearby to "📍 근처 손님",
                ).forEach { (option, label) ->
                    val selected = target == option
                    SiruCard(
                        modifier = Modifier.weight(1f),
                        borderColor = if (selected) palette.primary else palette.borderLight,
                        containerColor = if (selected) palette.primaryLight else palette.card,
                        onClick = { target = option },
                    ) {
                        Text(label, style = MaterialTheme.typography.titleSmall, color = palette.text)
                    }
                }
            }

            if (target == NotificationTarget.Nearby) {
                SiruCard(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10).forEach { km ->
                            val selected = radiusKm == km
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { radiusKm = km },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) palette.primaryFixed else palette.background,
                            ) {
                                Text(
                                    text = "${km}km",
                                    color = if (selected) Color.White else palette.textSub,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    RadiusMapCanvas(storeName = storeName, radiusKm = radiusKm)
                    Spacer(modifier = Modifier.height(8.dp))
                    val approx = when (radiusKm) { 3 -> 12; 5 -> 28; else -> 67 }
                    Text("반경 ${radiusKm}km 내 약 ${approx}명", style = MaterialTheme.typography.bodySmall, color = palette.textSub)
                }
            }

            SiruCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("알림 메시지", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    Text("${message.length}/40", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 40) message = it },
                    placeholder = { Text("오늘 마감 특가! 크루아상 모음 50% 할인해요 🥐") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("자주 쓰는 문구", style = MaterialTheme.typography.labelLarge, color = palette.textSub)
                    TextButton(onClick = { showAddPhraseDialog = true }) {
                        Text("+ 추가", color = palette.primary)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    phrases.forEach { phrase ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    val candidate = if (message.isBlank()) phrase else "$message $phrase"
                                    if (candidate.length <= 40) message = candidate
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = palette.primaryLight,
                            border = BorderStroke(1.dp, palette.borderLight),
                        ) {
                            Text(
                                text = phrase,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.primaryDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            SiruCard(modifier = Modifier.fillMaxWidth()) {
                Text("미리보기", style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
                Spacer(modifier = Modifier.height(4.dp))
                Text(storeName, style = MaterialTheme.typography.titleSmall, color = palette.text)
                Text(
                    text = message.ifBlank { "알림 메시지가 여기에 표시돼요." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSub,
                )
            }

            SiruCard(modifier = Modifier.fillMaxWidth()) {
                Text("최근 발송 내역", style = MaterialTheme.typography.titleMedium, color = palette.text)
                Spacer(modifier = Modifier.height(8.dp))
                if (history.isEmpty()) {
                    Text("아직 발송한 알림이 없어요", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                } else {
                    history.take(5).forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(color = palette.borderLight, modifier = Modifier.padding(vertical = 8.dp))
                        Text(item.message, style = MaterialTheme.typography.bodyMedium, color = palette.text)
                        Text(
                            "${item.recipientCount}명 대상 · ${item.sentAt.replace('T', ' ').take(16)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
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
            SiruPrimaryButton(
                text = "알림 보내기",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (message.trim().isEmpty()) {
                        context.toast("메시지를 입력해주세요.")
                    } else if (session.isLoggedIn()) {
                        showConfirmSend = true
                    }
                },
            )
        }
    }

    if (showAddPhraseDialog) {
        var phraseInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPhraseDialog = false },
            title = { Text("자주 쓰는 문구 추가") },
            text = {
                OutlinedTextField(
                    value = phraseInput,
                    onValueChange = { if (it.length <= 15) phraseInput = it },
                    placeholder = { Text("문구 입력 (최대 15자)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = phraseInput.trim()
                    if (trimmed.isNotBlank() && trimmed.length <= 15) {
                        val updated = phrases + trimmed
                        preferences.savePhrases(updated)
                        phrases = updated
                    }
                    showAddPhraseDialog = false
                }) { Text("추가") }
            },
            dismissButton = {
                TextButton(onClick = { showAddPhraseDialog = false }) { Text("취소") }
            },
        )
    }

    if (showConfirmSend) {
        AlertDialog(
            onDismissRequest = { showConfirmSend = false },
            title = { Text("알림 발송 확인") },
            text = { Text("단골 고객들에게 알림을 보내시겠어요?") },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = message.trim()
                    showConfirmSend = false
                    scope.launch {
                        runCatching {
                            val result = appModel.sendNotification(
                                RetrofitClient.memberId,
                                SendNotificationRequest(
                                    message = trimmed,
                                    targetType = target.apiValue,
                                    radiusKm = if (target == NotificationTarget.Nearby) radiusKm else null,
                                ),
                            ).data
                            context.toast("${result?.recipientCount ?: 0}명에게 발송 완료!", Toast.LENGTH_LONG)
                            message = ""
                            loadHistory()
                        }.onFailure {
                            context.toast("알림 발송에 실패했어요.")
                        }
                    }
                }) { Text("보내기") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSend = false }) { Text("취소") }
            },
        )
    }
}
