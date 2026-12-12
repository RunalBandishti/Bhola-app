package com.ola.companion.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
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
        val request = chain.request()
        val builder = request.newBuilder()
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

        val current = tokenStore.vehicleSession()
        val pinned = request.tag(VehicleSession::class.java)
        if (pinned != null && (pinned.version != current.version || pinned.vehicleId != null && pinned != current)) {
            throw IOException("Selected scooter or sign-in changed")
        }
        val session = pinned ?: current
        session.vehicleId?.let { builder.header("X-UDA-UUID", it) }
        // Read the live token so a refresh (which rotates it without changing the
        // session identity) is picked up by the next request.
        tokenStore.oemAuthToken?.takeUnless(String::isBlank)?.let { builder.header("X-ACCESS-TOKEN", it) }

        return chain.proceed(builder.build())
    }
}
