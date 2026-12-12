package com.ola.companion.data

import android.content.Context
import com.ola.companion.BuildConfig
import com.ola.companion.data.api.AuthApi
import com.ola.companion.data.api.MapsApi
import com.ola.companion.data.api.OlaApi
import com.ola.companion.data.api.TokenExchangeApi
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object Graph {

    private const val PLACEHOLDER_BASE_URL = "https://unconfigured.invalid/"

    @Volatile private var repo: OlaRepository? = null
    @Volatile private var tokens: TokenStore? = null
    @Volatile private var telegram: TelegramLogger? = null

    fun tokenStore(context: Context): TokenStore =
        tokens ?: synchronized(this) {
            tokens ?: TokenStore(context.applicationContext).also { tokens = it }
        }

    fun telegramLogger(context: Context): TelegramLogger =
        telegram ?: synchronized(this) {
            telegram ?: TelegramLogger(tokenStore(context)).also { telegram = it }
        }

    fun repository(context: Context): OlaRepository =
        repo ?: synchronized(this) {
            repo ?: build(context.applicationContext).also { repo = it }
        }

    /** Drops the cached repository so the next call rebuilds with a changed backend. */
    fun resetRepository() = synchronized(this) { repo = null }

    /** Normalizes a user-entered host into an `https://host/` base URL. */
    fun normalizeBaseUrl(raw: String): String {
        var url = raw.trim()
        if (url.isEmpty()) return ""
        if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) url = "https://$url"
        if (!url.endsWith("/")) url = "$url/"
        return url
    }

    /** Effective data host: the user's override, else the value baked into this build. */
    fun dataBaseUrl(context: Context): String {
        val override = tokenStore(context).backendBaseUrl?.takeIf { it.isNotBlank() }
        return override?.let(::normalizeBaseUrl) ?: BuildConfig.DATA_BASE_URL
    }

    /** False on open-source builds with no baked domain and no user override yet. */
    fun isConfigured(context: Context): Boolean = dataBaseUrl(context).isNotBlank()

    private fun build(context: Context): OlaRepository {
        val store = tokenStore(context)
        val dataBase = dataBaseUrl(context).ifBlank { PLACEHOLDER_BASE_URL }
        val authBase = BuildConfig.AUTH_BASE_URL.ifBlank { dataBase }
        val mapsBase = BuildConfig.MAPS_BASE_URL.ifBlank { dataBase }

        // Route HTTP logs through AppLog so they reach Telegram too. BASIC only:
        // method, URL, status and timing — never headers or bodies, so the
        // X-ACCESS-TOKEN and session tokens are not forwarded anywhere.
        val logging = HttpLoggingInterceptor { line -> AppLog.d("http", line) }.apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        fun <T> api(
            baseUrl: String,
            service: Class<T>,
            authenticator: okhttp3.Authenticator? = null,
            interceptors: List<Interceptor> = emptyList(),
        ): T =
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(
                    OkHttpClient.Builder()
                        .apply { interceptors.forEach { addInterceptor(it) } }
                        .apply { authenticator?.let { authenticator(it) } }
                        .addInterceptor(logging)
                        .connectTimeout(20, TimeUnit.SECONDS)
                        .readTimeout(30, TimeUnit.SECONDS)
                        .build(),
                )
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(service)

        val dataInterceptor = KongInterceptor(context, store)
        val authInterceptor = AuthInterceptor(store)
        val authBodyLogger = AuthBodyLogger()

        // Refresh client carries the Kong headers but NOT the authenticator, so a
        // 401 on the refresh call cannot re-enter the refresh path.
        val refreshApi = api(dataBase, com.ola.companion.data.api.RefreshApi::class.java, interceptors = listOf(dataInterceptor))
        // One shared authenticator so refreshes are serialised across every data client.
        val tokenAuthenticator = TokenAuthenticator(store) { refreshApi }

        return OlaRepository(
            api = api(dataBase, OlaApi::class.java, tokenAuthenticator, listOf(dataInterceptor)),
            authApi = api(authBase, AuthApi::class.java, interceptors = listOf(authInterceptor, authBodyLogger)),
            tokenExchangeApi = api(dataBase, TokenExchangeApi::class.java, interceptors = listOf(dataInterceptor)),
            mapsApi = api(mapsBase, MapsApi::class.java, interceptors = listOf(dataInterceptor)),
            full = api(dataBase, com.ola.companion.data.api.FullOlaApi::class.java, tokenAuthenticator, listOf(dataInterceptor)),
            tokenStore = store,
            context = context,
            dataBaseUrl = dataBase,
        )
    }
}
