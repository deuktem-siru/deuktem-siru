package com.example.deuktemsiru_buyer

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.deuktemsiru_buyer.data.remote.RetrofitClient
import com.example.deuktemsiru_buyer.data.repository.CartRepository
import com.example.deuktemsiru_buyer.data.repository.RemoteStoreRepository
import com.example.deuktemsiru_buyer.data.repository.SessionManager
import com.example.deuktemsiru_buyer.domain.payment.PaymentModel
import com.example.deuktemsiru_buyer.presentation.viewmodel.HomeViewModel
import com.example.deuktemsiru_buyer.presentation.viewmodel.PaymentViewModel

object AppGraph {
    val storeRepository by lazy { RemoteStoreRepository(RetrofitClient.api) }
    private val factory = viewModelFactory {
        initializer { HomeViewModel(storeRepository) }
    }

    fun homeModel(owner: ViewModelStoreOwner) = ViewModelProvider(owner, factory)[HomeViewModel::class.java]

    fun cartRepository(session: SessionManager) = CartRepository(RetrofitClient.api, session)

    fun payment(owner: ViewModelStoreOwner, session: SessionManager) = ViewModelProvider(owner, viewModelFactory {
        initializer { PaymentViewModel(PaymentModel(RetrofitClient.api, session, cartRepository(session))) }
    })[PaymentViewModel::class.java]
}
