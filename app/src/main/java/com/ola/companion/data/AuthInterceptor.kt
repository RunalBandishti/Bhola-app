package com.ola.companion.data

import android.os.Build
import android.util.Base64
import okhttp3.Interceptor
import okhttp3.Response
import okio.Buffer
import java.security.MessageDigest

/**
 * Android login-SDK headers, transcribed from the shipped app's LoginRequestInterceptor
 * (`kj/d.java`). The decisive field is `X-REQUEST-ID`: the server requires it to be
 * `base64(SHA-1(encodedPath?query + body bytes))`, a request-integrity hash. Sending a
 * random value there is what produced the persistent 400 "error" on OTP requests.
 */
class AuthInterceptor(private val tokenStore: TokenStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()

        val bodyBytes = original.body?.let { body ->
            val buffer = Buffer()
            body.writeTo(buffer)
            buffer.readByteArray()
        } ?: ByteArray(0)

        val urlFile = buildString {
            append(original.url.encodedPath)
            original.url.encodedQuery?.let { append('?').append(it) }
        }
        val digest = MessageDigest.getInstance("SHA-1").apply {
            update(urlFile.toByteArray(Charsets.UTF_8))
            update(bodyBytes)
        }.digest()
        val requestId = Base64.encodeToString(digest, Base64.NO_WRAP)

        val osVersion = Build.VERSION.RELEASE ?: "0"
        val builder = original.newBuilder()
            .header("content-type", "application/json")
            .header("accept", "*/*")
            .header("client", "android")
            .header("api-key", API_KEY)
            .header("app_version", "1.0.0")
            .header("os", "android_$osVersion")
            .header("User-Agent", "olaconsumerapploginsdk/1.0.0 (android/$osVersion)")
            .header("X-DEVICE-MODEL", Build.MODEL ?: "android")
            .header("X-SESSION-ID", tokenStore.sessionId)
            .header("X-TRACE-ID", System.currentTimeMillis().toString())
            .header("X-REQUEST-ID", requestId)

        tokenStore.loginBearer?.takeIf { it.isNotBlank() }?.let {
            builder.header("Authorization", "consumerapps $it")
        }

        return chain.proceed(builder.build())
    }

    private companion object {
        // Android login-SDK key from kj/d.java, counterpart to iOS's i@hon1.
        const val API_KEY = "@ndro1d"
    }
}
