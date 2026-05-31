package com.example.deuktemsiru_seller.presentation.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.deuktemsiru_seller.data.remote.ApiService
import com.example.deuktemsiru_seller.domain.model.SettlementItem
import com.example.deuktemsiru_seller.domain.model.SettlementWithdrawRequest
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class SettlementViewModel(private val api: ApiService, private val sellerId: Long) : ViewModel() {
    val current = YearMonth.now(ZoneId.of("Asia/Seoul"))
    var month by mutableStateOf(current)
        private set
    var items by mutableStateOf(emptyList<SettlementItem>())
        private set
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    init { load(current) }

    fun load(target: YearMonth) = update {
        month = target
        items = checkNotNull(api.getSettlements(sellerId, target.year, target.monthValue).data).settlements
    }

    fun withdraw() {
        if (items.firstOrNull()?.canWithdraw != true) return
        val history = items.drop(1)
        update {
            val request = SettlementWithdrawRequest(month.year, month.monthValue)
            val saved = checkNotNull(api.requestWithdrawal(sellerId, request).data)
            items = listOf(saved) + history
        }
    }

    private fun update(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        failed = false
        items = emptyList()
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            } finally {
                busy = false
            }
        }
    }
}
