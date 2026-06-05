package com.example.deuktemsiru_seller

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.domain.sales.SalesModel
import com.example.deuktemsiru_seller.presentation.viewmodel.SalesViewModel

object AppGraph {
    private val factory = viewModelFactory {
        initializer { SalesViewModel(SalesModel({ RetrofitClient.api }) { RetrofitClient.memberId }) }
    }

    fun sales(owner: ViewModelStoreOwner) = ViewModelProvider(owner, factory)[SalesViewModel::class.java]
}
