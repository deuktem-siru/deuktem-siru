package com.example.deuktemsiru_seller

import android.app.Application
import com.example.deuktemsiru_seller.data.remote.Push
import com.example.deuktemsiru_seller.data.repository.SessionManager
import com.kakao.sdk.common.KakaoSdk

class DeuktemsiruSellerApp : Application() {

    val session: SessionManager by lazy { SessionManager(this) }

    override fun onCreate() {
        super.onCreate()
        KakaoSdk.init(this, BuildConfig.KAKAO_NATIVE_APP_KEY)
        Push.ensureChannel(this)
        session
    }
}
