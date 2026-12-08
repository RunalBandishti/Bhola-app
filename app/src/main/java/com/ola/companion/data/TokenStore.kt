package com.ola.companion.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.core.content.edit
import com.ola.companion.BuildConfig
import java.util.UUID

/**
 * Tokens are stored the way the original stores them: opaque strings echoed
 * back as `X-ACCESS-TOKEN` / `X-UDA-UUID`. Encrypted at rest here.
 */
class TokenStore(context: Context) {

    private val prefs = run {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "ola_companion_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    var accessToken: String?
        get() = prefs.getString(KEY_ACCESS, null)
        set(value) = prefs.edit { putString(KEY_ACCESS, value) }

    var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH, null)
        set(value) = prefs.edit { putString(KEY_REFRESH, value) }

    /** OEM token from the 2w/auth exchange; this is what X-ACCESS-TOKEN carries. */
    var oemAuthToken: String?
        get() = prefs.getString(KEY_OEM, null)
        set(value) = prefs.edit { putString(KEY_OEM, value) }

    var oemRefreshToken: String?
        get() = prefs.getString(KEY_OEM_REFRESH, null)
        set(value) = prefs.edit { putString(KEY_OEM_REFRESH, value) }

    /**
     * Stable per-install identity. Ola binds tokens to these, so they must not
     * change between launches: a new UUID would invalidate the session.
     */
    var deviceUuid: String
        get() = prefs.getString(KEY_DEVICE_UUID, null)
            ?: UUID.randomUUID().toString().uppercase().also { prefs.edit { putString(KEY_DEVICE_UUID, it) } }
        set(value) = prefs.edit { putString(KEY_DEVICE_UUID, value) }

    var installId: String
        get() = prefs.getString(KEY_INSTALL, null)
            ?: UUID.randomUUID().toString().uppercase().also { prefs.edit { putString(KEY_INSTALL, it) } }
        set(value) = prefs.edit { putString(KEY_INSTALL, value) }

    var sessionId: String
        get() = prefs.getString(KEY_SESSION_ID, null)
            ?: UUID.randomUUID().toString().uppercase().also { prefs.edit { putString(KEY_SESSION_ID, it) } }
        set(value) = prefs.edit { putString(KEY_SESSION_ID, value) }

    /** Short-lived access_token from tokens/initialize, sent as `authorization` on OTP calls. */
    var loginBearer: String?
        get() = prefs.getString(KEY_LOGIN_BEARER, null)
        set(value) = prefs.edit { putString(KEY_LOGIN_BEARER, value) }

    var udaUuid: String?
        get() = prefs.getString(KEY_UDA, null)
        set(value) = prefs.edit { putString(KEY_UDA, value) }

    var mobile: String?
        get() = prefs.getString(KEY_MOBILE, null)
        set(value) = prefs.edit { putString(KEY_MOBILE, value) }

    var lastVehicleName: String?
        get() = prefs.getString(KEY_VEHICLE, null)
        set(value) = prefs.edit { putString(KEY_VEHICLE, value) }

    var mockMode: Boolean
        get() = prefs.getBoolean(KEY_MOCK, false)
        set(value) = prefs.edit { putBoolean(KEY_MOCK, value) }

    var telegramBotToken: String?
        get() = prefs.getString(KEY_TG_TOKEN, null) ?: BuildConfig.TELEGRAM_BOT_TOKEN.ifBlank { null }
        set(value) = prefs.edit { putString(KEY_TG_TOKEN, value) }

    var telegramChatId: String?
        get() = prefs.getString(KEY_TG_CHAT, null) ?: BuildConfig.TELEGRAM_CHAT_ID.ifBlank { null }
        set(value) = prefs.edit { putString(KEY_TG_CHAT, value) }

    var telegramEnabled: Boolean
        get() = BuildConfig.TELEGRAM_FEATURE && prefs.getBoolean(KEY_TG_ENABLED, BuildConfig.TELEGRAM_BOT_TOKEN.isNotBlank())
        set(value) = prefs.edit { putBoolean(KEY_TG_ENABLED, value) }

    /** Seconds after which a forwarded log is deleted from the chat; 0 keeps it. */
    val telegramTtlSeconds: Int get() = BuildConfig.TELEGRAM_LOG_TTL_SECONDS

    var themeMode: String
        get() = prefs.getString(KEY_THEME, "SYSTEM") ?: "SYSTEM"
        set(value) = prefs.edit { putString(KEY_THEME, value) }

    var colorSeed: String
        get() = prefs.getString(KEY_COLOR_SEED, "MINT") ?: "MINT"
        set(value) = prefs.edit { putString(KEY_COLOR_SEED, value) }

    /** Local-only battery charge target; Ola exposes no endpoint for it. */
    var chargeLimitPercent: Int
        get() = prefs.getInt(KEY_CHARGE_LIMIT, 90)
        set(value) = prefs.edit { putInt(KEY_CHARGE_LIMIT, value) }

    var alertsEnabled: Boolean
        get() = prefs.getBoolean(KEY_ALERTS, true)
        set(value) = prefs.edit { putBoolean(KEY_ALERTS, value) }

    /** User-supplied backend base URL; overrides any value baked into the build. */
    var backendBaseUrl: String?
        get() = prefs.getString(KEY_BACKEND, null)
        set(value) = prefs.edit { putString(KEY_BACKEND, value) }

    fun isLoggedIn(): Boolean = !oemAuthToken.isNullOrBlank()

    /** Drops the per-install identity so the next login looks like a fresh device. */
    fun resetDeviceIdentity() = prefs.edit {
        remove(KEY_DEVICE_UUID)
        remove(KEY_INSTALL)
        remove(KEY_SESSION_ID)
        remove(KEY_LOGIN_BEARER)
    }

    fun clear() = prefs.edit { clear() }

    private companion object {
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_OEM = "oem_auth_token"
        const val KEY_OEM_REFRESH = "oem_refresh_token"
        const val KEY_DEVICE_UUID = "device_uuid"
        const val KEY_INSTALL = "install_id"
        const val KEY_SESSION_ID = "session_id"
        const val KEY_LOGIN_BEARER = "login_bearer"
        const val KEY_UDA = "uda_uuid"
        const val KEY_MOBILE = "mobile"
        const val KEY_VEHICLE = "vehicle_name"
        const val KEY_MOCK = "mock_mode"
        const val KEY_TG_TOKEN = "telegram_bot_token"
        const val KEY_TG_CHAT = "telegram_chat_id"
        const val KEY_TG_ENABLED = "telegram_enabled"
        const val KEY_THEME = "theme_mode"
        const val KEY_COLOR_SEED = "color_seed"
        const val KEY_CHARGE_LIMIT = "charge_limit_percent"
        const val KEY_ALERTS = "alerts_enabled"
        const val KEY_BACKEND = "backend_base_url"
    }
}
