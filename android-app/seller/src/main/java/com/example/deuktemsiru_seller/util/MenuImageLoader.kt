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
import java.net.HttpURLConnection

@Composable
fun rememberRemoteMenuImage(imageUrl: String?): State<ImageBitmap?> =
    produceState<ImageBitmap?>(initialValue = null, key1 = imageUrl) {
        val resolved = imageUrl?.trim()?.takeIf { menuPath.matches(it) }
        value = if (resolved == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val url = URI(RetrofitClient.BASE_URL).resolve(resolved).toURL()
                    val connection = url.openConnection() as HttpURLConnection
                    try {
                        connection.instanceFollowRedirects = false
                        connection.connectTimeout = 5_000
                        connection.readTimeout = 5_000
                        if (connection.responseCode != 200) return@runCatching null
                        connection.inputStream.use(BitmapFactory::decodeStream)?.asImageBitmap()
                    } finally {
                        connection.disconnect()
                    }
                }.getOrNull()
            }
        }
    }

internal val menuPath = Regex("""/uploads/menu-images/[a-f0-9-]{36}\.(?:jpe?g|png|gif|webp)""")
