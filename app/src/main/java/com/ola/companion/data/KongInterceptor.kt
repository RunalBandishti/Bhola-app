package com.ola.companion.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import okhttp3.Interceptor
import okhttp3.Response
import java.util.UUID

/**
 * Mirrors the original `KongInterceptor` (sq/e.java) + `ConstantDataRepository` (uq/h.java).
 * Every request carries the same fixed device headers the shipped app sends.
 */
class KongInterceptor(
    private val context: Context,
    private val tokenStore: TokenStore,
) : Interceptor {

    private val deviceId: String by lazy {
        @SuppressLint("HardwareIds")
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: UUID.randomUUID().toString()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
            .header("X-Device-ID", deviceId)
            .header("X-Request-ID", UUID.randomUUID().toString())
            .header("X-APP-VERSION", "v5.7.0")
            .header("X-Device-APP", "COMPANION_APP")
            .header("locale", "en")
            .header("country_code", "IN")
            .header("User-Agent", "ANDROID")
            .header("config_locale", "en")
            .header("client", "APP")
            .header("priority", "u=3, i")

        tokenStore.udaUuid?.takeIf { it.isNotBlank() }?.let { builder.header("X-UDA-UUID", it) }
        tokenStore.oemAuthToken?.takeIf { it.isNotBlank() }?.let { builder.header("X-ACCESS-TOKEN", it) }

        return chain.proceed(builder.build())
    }
}
