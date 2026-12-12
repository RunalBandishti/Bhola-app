package com.ola.companion.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.core.content.edit
import com.ola.companion.BuildConfig
import com.ola.companion.data.model.OemTokenData
import com.ola.companion.data.model.Session
import com.ola.companion.data.model.VehicleProfile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.UUID

/**
 * The vehicle identity that a request is pinned to. Deliberately does NOT carry
 * the OEM token: token rotation (refresh) must not change a session's identity,
 * or in-flight reads would be treated as "scooter changed". The interceptor reads
 * the live token from the store instead.
 */
@ConsistentCopyVisibility
data class VehicleSession internal constructor(
    internal val version: Long,
    internal val selectionRevision: Long,
    internal val vehicleId: String?,
    internal val hasToken: Boolean,
) {
    override fun toString(): String = "VehicleSession(version=$version)"
}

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

    private var sessionVersion = 0L
    private var selectionRevision = 0L

    val accessToken: String?
        get() = prefs.getString(KEY_ACCESS, null)

    /** OEM token from the 2w/auth exchange; this is what X-ACCESS-TOKEN carries. */
    var oemAuthToken: String?
        get() = prefs.getString(KEY_OEM, null)
        @Synchronized set(value) {
            if (value == oemAuthToken) return
            prefs.edit {
                clearSessionData()
                putString(KEY_OEM, value)
            }
            sessionVersion++
        }

    /** Refresh token from the 2w/auth exchange; sent as X-REFRESH-TOKEN on refresh. */
    val oemRefreshToken: String?
        get() = prefs.getString(KEY_OEM_REFRESH, null)

    /**
     * Rotates the OEM access (and optionally refresh) token after a 401 refresh,
     * keeping the vehicle selection and session identity intact: this must NOT
     * bump sessionVersion, or every pinned request would be rejected.
     * Returns false if the session was cleared meanwhile (nothing to rotate).
     */
    @Synchronized
    internal fun updateOemTokens(access: String, refresh: String?): Boolean {
        if (!isLoggedIn()) return false
        prefs.edit {
            putString(KEY_OEM, access)
            if (!refresh.isNullOrBlank()) putString(KEY_OEM_REFRESH, refresh)
        }
        return true
    }

    private val _forcedLogout = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when a refresh failed irrecoverably and the UI must return to login. */
    val forcedLogout: SharedFlow<Unit> get() = _forcedLogout

    /** Clears the session and signals the UI to route back to login (from the 401 path). */
    fun signalForcedLogout() {
        clearSession()
        _forcedLogout.tryEmit(Unit)
    }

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

    val udaUuid: String?
        @Synchronized get() = if (isLoggedIn() && prefs.getBoolean(KEY_VEHICLE_VERIFIED, false)) {
            prefs.getString(KEY_UDA, null)
        } else null

    val mobile: String?
        get() = prefs.getString(KEY_MOBILE, null)

    val lastVehicleName: String?
        @Synchronized get() = if (udaUuid == null) null else prefs.getString(KEY_VEHICLE, null)

    /**
     * Whether the selected vehicle is shared with this user (user_type == SECONDARY),
     * persisted at selection so a cold start — before vehicle discovery reloads — can
     * still tell owner-only controls apart from read-only ones. Defaults to false only
     * when nothing was ever selected.
     */
    val selectedVehicleShared: Boolean
        @Synchronized get() = udaUuid != null && prefs.getBoolean(KEY_VEHICLE_SHARED, false)

    /** Older installs may have kept a vehicle ID after replacing the OEM token. */
    @Synchronized
    internal fun preferredVehicleId(version: Long): String? =
        if (sessionVersion == version && isLoggedIn()) prefs.getString(KEY_UDA, null)?.takeUnless(String::isBlank)
        else null

    @Synchronized
    internal fun vehicleSession(): VehicleSession {
        val token = oemAuthToken?.takeUnless(String::isBlank)
        val vehicleId = if (token == null) null else udaUuid?.takeUnless(String::isBlank)
        return VehicleSession(sessionVersion, selectionRevision, vehicleId, token != null)
    }

    @Synchronized
    internal fun saveAuthenticatedSession(version: Long, mobile: String, session: Session, oem: OemTokenData): Boolean {
        if (sessionVersion != version) return false
        prefs.edit {
            clearSessionData()
            putString(KEY_ACCESS, session.id)
            putString(KEY_REFRESH, session.refreshToken)
            putString(KEY_OEM, oem.oemAuthToken)
            putString(KEY_OEM_REFRESH, oem.oemRefreshToken)
            putString(KEY_MOBILE, mobile)
        }
        sessionVersion++
        return true
    }

    @Synchronized
    internal fun saveVehicle(version: Long, vehicle: VehicleProfile): Boolean {
        if (sessionVersion != version || !isLoggedIn()) return false
        val selectionChanged = udaUuid != vehicle.id
        prefs.edit {
            putString(KEY_UDA, vehicle.id)
            putString(KEY_VEHICLE, vehicle.name)
            putBoolean(KEY_VEHICLE_VERIFIED, true)
            putBoolean(KEY_VEHICLE_SHARED, vehicle.isShared)
        }
        if (selectionChanged) selectionRevision++
        return true
    }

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

    @Synchronized
    internal fun clearSession() {
        prefs.edit { clearSessionData() }
        sessionVersion++
    }

    private fun SharedPreferences.Editor.clearSessionData() {
        remove(KEY_ACCESS)
        remove(KEY_REFRESH)
        remove(KEY_OEM)
        remove(KEY_OEM_REFRESH)
        remove(KEY_MOBILE)
        remove(KEY_LOGIN_BEARER)
        remove(KEY_UDA)
        remove(KEY_VEHICLE)
        remove(KEY_VEHICLE_VERIFIED)
        remove(KEY_VEHICLE_SHARED)
    }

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
        const val KEY_VEHICLE_VERIFIED = "vehicle_selection_verified"
        const val KEY_VEHICLE_SHARED = "vehicle_shared"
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
