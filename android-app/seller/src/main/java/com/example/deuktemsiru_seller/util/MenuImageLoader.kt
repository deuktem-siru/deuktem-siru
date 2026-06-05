package com.example.deuktemsiru_seller.util

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URL

@Composable
fun rememberRemoteMenuImage(imageUrl: String?): State<ImageBitmap?> =
    produceState<ImageBitmap?>(initialValue = null, key1 = imageUrl) {
        val resolved = imageUrl?.trim()?.takeIf { it.isNotBlank() }?.let(::resolveImageUrl)
        value = if (resolved == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    URL(resolved).openConnection().apply {
                        connectTimeout = 5_000
                        readTimeout = 5_000
                    }.getInputStream().use(BitmapFactory::decodeStream)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }

private fun resolveImageUrl(imageUrl: String): String {
    val uri = URI(imageUrl)
    return if (uri.isAbsolute) imageUrl else URI(RetrofitClient.BASE_URL).resolve(imageUrl).toString()
}
