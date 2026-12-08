package com.ola.companion.data

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.ola.companion.data.api.AuthApi
import com.ola.companion.data.api.MapsApi
import com.ola.companion.data.api.OlaApi
import com.ola.companion.data.api.TokenExchangeApi
import com.ola.companion.data.model.ApiEnvelope
import com.ola.companion.data.model.BatteryConsumptionSummary
import com.ola.companion.data.model.ChargerPlace
import com.ola.companion.data.model.RideHistorySearchRequest
import com.ola.companion.data.model.RidePagination
import com.ola.companion.data.model.RideRecord
import com.ola.companion.data.model.RideSearchCriteria
import com.ola.companion.data.model.ScooterInfo
import com.ola.companion.data.model.ScooterStatus
import com.ola.companion.data.model.InitiateLoginRequest
import com.ola.companion.data.model.OemTokenExchangeRequest
import com.ola.companion.data.model.InitiateLoginResponse
import com.ola.companion.data.model.VerifyOtpRequest
import com.ola.companion.data.model.VerifyOtpResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.util.UUID

sealed interface Result<out T> {
    data class Ok<T>(val value: T) : Result<T>
    data class Err(val message: String, val code: Int? = null) : Result<Nothing>
}

private const val INIT_ATTEMPTS = 3

/**
 * Talks to the real Kong gateway using the recovered contract. When the user has
 * Live-only: all reads require a valid OEM token.
 */
class OlaRepository(
    private val api: OlaApi,
    private val authApi: AuthApi,
    private val tokenExchangeApi: TokenExchangeApi,
    private val mapsApi: MapsApi,
    @Suppress("unused") val full: com.ola.companion.data.api.FullOlaApi,
    private val tokenStore: TokenStore,
    context: Context,
    private val dataBaseUrl: String,
) {
    private val androidId: String =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: UUID.randomUUID().toString()

    private val deviceModel: String = Build.MODEL ?: "android"

    val isLive: Boolean get() = !tokenStore.oemAuthToken.isNullOrBlank()

    /**
     * Step 1 of the captured flow. Establishes the login session that the OTP
     * endpoints expect; its access_token is not the OEM token.
     */
    suspend fun initializeSession(): Result<Unit> = withContext(Dispatchers.IO) {
        var lastErr: Result.Err = Result.Err("Session init failed")
        repeat(INIT_ATTEMPTS) { attempt ->
            tokenStore.loginBearer = null
            try {
                val response = authApi.initializeSession(
                    uniqueId = tokenStore.sessionId,
                    deviceId = tokenStore.deviceUuid,
                    installId = tokenStore.installId,
                    body = mapOf("adfv" to tokenStore.deviceUuid),
                )
                val bearer = response.body()?.sessionTokens?.accessToken
                if (response.isSuccessful && !bearer.isNullOrBlank()) {
                    tokenStore.loginBearer = bearer
                    AppLog.i("login", "initialize ok, bearer acquired (attempt ${attempt + 1})")
                    return@withContext Result.Ok(Unit)
                }
                val errBody = response.errorBody()?.string().orEmpty()
                AppLog.e("login", "initialize attempt ${attempt + 1} failed ${response.code()}: ${errBody.take(160)}")
                lastErr = Result.Err(
                    if (response.isSuccessful) "Session init returned no token" else httpMessage(response.code()),
                    response.code(),
                )
                val authFailure = response.code() == 500 || errBody.contains("AUTH_FAILURE", true)
                if (authFailure && attempt >= 1) {
                    tokenStore.resetDeviceIdentity()
                    AppLog.i("login", "reset device identity after repeated AUTH_FAILURE")
                }
            } catch (e: Exception) {
                AppLog.e("login", "initialize attempt ${attempt + 1} error", e)
                lastErr = Result.Err(e.message ?: "Network error")
            }
            if (attempt < INIT_ATTEMPTS - 1) delay(600L * (attempt + 1))
        }
        lastErr
    }

    /** Step 3: asks Ola to send the OTP and returns the verification id. */
    suspend fun requestOtp(mobile: String): Result<InitiateLoginResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.initiateLoginSignup(
                body = InitiateLoginRequest(
                    mobile = mobile,
                    adfv = tokenStore.deviceUuid,
                    installId = tokenStore.installId,
                    deviceModel = deviceModel,
                    deviceId = tokenStore.deviceUuid,
                ),
            )
            val body = response.body()
            when {
                !response.isSuccessful -> {
                    AppLog.e("login", "requestOtp failed ${response.code()}: ${response.errorBody()?.string()?.take(200)}")
                    Result.Err(httpMessage(response.code()), response.code())
                }
                body != null -> {
                    AppLog.i("login", "OTP requested, next=${body.nextScreen}, verificationId set=${body.verificationId != null}")
                    Result.Ok(body)
                }
                else -> Result.Err("Empty response")
            }
        } catch (e: Exception) {
            AppLog.e("login", "requestOtp error", e)
            Result.Err(e.message ?: "Network error")
        }
    }

    /**
     * Steps 4 and 5: verifies the OTP, then exchanges the Ola session for the OEM
     * token that every data call carries as X-ACCESS-TOKEN.
     */
    suspend fun verifyOtp(mobile: String, verificationId: String, code: String): Result<VerifyOtpResponse> =
        withContext(Dispatchers.IO) {
            try {
                val response = authApi.verifyLoginOtp(
                    body = VerifyOtpRequest(
                        deviceModel = deviceModel,
                        installId = tokenStore.installId,
                        code = code,
                        mobile = mobile,
                        verificationId = verificationId,
                        deviceId = tokenStore.deviceUuid,
                        adfv = tokenStore.deviceUuid,
                    ),
                )
                val body = response.body()
                if (!response.isSuccessful || body?.session == null) {
                    return@withContext Result.Err(httpMessage(response.code()), response.code())
                }

                val session = body.session
                tokenStore.accessToken = session.id
                tokenStore.refreshToken = session.refreshToken
                tokenStore.mobile = mobile

                exchangeForOemToken(session.id.orEmpty(), session.refreshToken.orEmpty())
                    .let { exchange ->
                        when (exchange) {
                            is Result.Ok -> {
                                tokenStore.oemAuthToken = exchange.value
                                Result.Ok(body)
                            }
                            is Result.Err -> exchange
                        }
                    }
            } catch (e: Exception) {
                Result.Err(e.message ?: "Network error")
            }
        }

    /** Registers this device, then trades the Ola session for the OEM JWT. */
    private suspend fun exchangeForOemToken(sessionId: String, refreshToken: String): Result<String> =
        try {
            runCatching { tokenExchangeApi.registerDevice() }
            val response = tokenExchangeApi.exchangeOemToken(
                OemTokenExchangeRequest(olaRefreshToken = refreshToken, olaAuthToken = sessionId),
            )
            val data = response.body()?.data
            when {
                !response.isSuccessful -> Result.Err(httpMessage(response.code()), response.code())
                data?.oemAuthToken != null -> {
                    tokenStore.oemRefreshToken = data.oemRefreshToken
                    Result.Ok(data.oemAuthToken)
                }
                else -> Result.Err("Token exchange returned no oem_auth_token")
            }
        } catch (e: Exception) {
            Result.Err(e.message ?: "Token exchange failed")
        }

    suspend fun scooterStatus(): Result<ScooterStatus> {
        ensureVehicle()
        return call { api.scooterStatus() }
    }

    @Volatile private var cachedInfo: ScooterInfo? = null

    suspend fun scooterInfo(): Result<ScooterInfo> {
        ensureVehicle()
        return call { api.scooterInfo() }.also { if (it is Result.Ok) cachedInfo = it.value }
    }

    var chargeLimit: Int
        get() = tokenStore.chargeLimitPercent
        set(value) { tokenStore.chargeLimitPercent = value.coerceIn(50, 100) }

    /**
     * Ride-stats search returns nothing without these two filters; the shipped
     * app sends the vehicle's variant number and colour (RideStatsRepoImpl).
     */
    private suspend fun rideCriteria(): List<RideSearchCriteria> {
        val info = cachedInfo ?: (scooterInfo() as? Result.Ok)?.value
        return buildList {
            info?.vehicleVariantNumber?.let { add(RideSearchCriteria("scooterVariant", "equals", it.toString())) }
            info?.vehicleColor?.takeIf { it.isNotBlank() }?.let { add(RideSearchCriteria("scooterColor", "equals", it)) }
        }
    }

    /**
     * Vehicle endpoints need X-UDA-UUID, which the account's order list supplies.
     * Fetched once and cached; a token with no linked vehicle leaves it unset and
     * the vehicle calls return the server's "no vehicle" state.
     */
    /** Read-only invocation of any catalogued GET endpoint, for the explorer. */
    suspend fun rawGet(path: String): Result<String> = withContext(Dispatchers.IO) {
        if (!isLive) return@withContext Result.Err("Sign in to call live endpoints")
        try {
            ensureVehicle()
            val url = dataBaseUrl + path.trimStart('/')
            val response = api.rawGet(url)
            val body = response.body()?.string().orEmpty()
            if (!response.isSuccessful) Result.Err("${response.code()} ${body.take(160)}", response.code())
            else Result.Ok(prettyJson(body))
        } catch (e: Exception) {
            Result.Err(e.message ?: "Network error")
        }
    }

    suspend fun setDriveMode(mode: String): Result<Unit> {
        return call {
            api.setCustomDriveMode(mapOf("name" to mode, "is_set_by_user" to true, "status" to "ACTIVE"))
        }.map { }
    }

    suspend fun ensureVehicle(): Result<String> {
        tokenStore.udaUuid?.takeIf { it.isNotBlank() }?.let { return Result.Ok(it) }
        return withContext(Dispatchers.IO) {
            try {
                val response = api.ordersInfo()
                val vehicle = response.body()?.data?.twoWheeler?.firstOrNull { !it.udaUuid.isNullOrBlank() }
                when {
                    !response.isSuccessful -> Result.Err(httpMessage(response.code()), response.code())
                    vehicle?.udaUuid != null -> {
                        tokenStore.udaUuid = vehicle.udaUuid
                        tokenStore.lastVehicleName = vehicle.scooterName ?: vehicle.vehicleVariant
                        Result.Ok(vehicle.udaUuid)
                    }
                    else -> Result.Err("No scooter linked to this account")
                }
            } catch (e: Exception) {
                Result.Err(e.message ?: "Network error")
            }
        }
    }

    suspend fun toggleLock(lock: Boolean): Result<Unit> {
        return call {
            api.sendFeatureCommand(
                com.ola.companion.data.model.FeatureCommandRequest(
                    command = "LOCK",
                    value = if (lock) "true" else "false",
                    udaUuid = tokenStore.udaUuid,
                ),
            )
        }.map { }
    }

    suspend fun rideHistory(weeks: Int = 10, limit: Int = 40): Result<List<RideRecord>> {
        if (!isLive) return Result.Err("Sign in to see rides")
        return withContext(Dispatchers.IO) {
            try {
                ensureVehicle()
                val url = dataBaseUrl + "v1/ride-stats/history/search"
                val now = System.currentTimeMillis()
                val week = 7L * 24 * 60 * 60 * 1000
                val day = 24L * 60 * 60 * 1000
                val collected = LinkedHashMap<String, RideRecord>()
                var lastError: Int? = null
                for (i in 0 until weeks) {
                    val start = now - (i + 1) * week
                    val end = now - i * week + day
                    val criteria = listOf(
                        RideSearchCriteria("startTime", "greater_than_equals", start),
                        RideSearchCriteria("startTime", "less_than_equals", end),
                    )
                    val body = com.google.gson.Gson().toJsonTree(
                        RideHistorySearchRequest(pagination = null, searchCriteria = criteria),
                    )
                    val response = api.rawPost(url, body)
                    if (!response.isSuccessful) { lastError = response.code(); continue }
                    val raw = response.body()?.string().orEmpty()
                    parseRideHistory(raw).forEach { ride ->
                        val key = ride.rideId ?: ride.startTime?.toString() ?: return@forEach
                        collected.putIfAbsent(key, ride)
                    }
                }
                val rides = collected.values.sortedByDescending { it.startTime ?: 0L }.take(limit)
                AppLog.i("rides", "history parsed ${rides.size} rides over $weeks weeks")
                when {
                    rides.isNotEmpty() -> Result.Ok(rides)
                    lastError != null -> Result.Err(httpMessage(lastError), lastError)
                    else -> Result.Ok(rides)
                }
            } catch (e: Exception) {
                AppLog.e("rides", "history error", e)
                Result.Err(e.message ?: "Network error")
            }
        }
    }

    private fun parseRideHistory(raw: String): List<RideRecord> {
        if (raw.isBlank()) return emptyList()
        val root = runCatching { com.google.gson.JsonParser.parseString(raw) }.getOrNull() ?: return emptyList()
        val array = findRideArray(root) ?: return emptyList()
        val gson = com.google.gson.Gson()
        return array.mapNotNull { el ->
            runCatching { gson.fromJson(el, RideRecord::class.java) }.getOrNull()
        }.filter { it.rideId != null || it.startTime != null }
    }

    private fun findRideArray(el: com.google.gson.JsonElement): com.google.gson.JsonArray? {
        when {
            el.isJsonObject -> {
                val obj = el.asJsonObject
                obj.get("rideHistory")?.takeIf { it.isJsonArray }?.let { return it.asJsonArray }
                for (entry in obj.entrySet()) findRideArray(entry.value)?.let { return it }
            }
            el.isJsonArray -> {
                val arr = el.asJsonArray
                if (arr.size() > 0 && arr[0].isJsonObject) {
                    val first = arr[0].asJsonObject
                    if (first.has("rideId") || first.has("startTime")) return arr
                }
                for (child in arr) findRideArray(child)?.let { return it }
            }
        }
        return null
    }

    suspend fun batteryStats(): Result<BatteryConsumptionSummary> {
        return call { api.batteryConsumptionStats() }.let { r ->
            when (r) {
                is Result.Ok -> r.value.summary?.let { Result.Ok(it) } ?: Result.Err("No summary")
                is Result.Err -> r
            }
        }
    }

    suspend fun allTimeRideStats(): Result<com.ola.companion.data.model.AllTimeRideStats> {
        if (!isLive) return Result.Err("Sign in to see stats")
        ensureVehicle()
        return call { api.allTimeRideStats(RideHistorySearchRequest(searchCriteria = rideCriteria())) }
    }

    suspend fun nearbyChargers(lat: Double, lon: Double): Result<List<ChargerPlace>> {
        return withContext(Dispatchers.IO) {
            try {
                val response = mapsApi.nearbyChargers(location = "$lat,$lon", radius = 5000)
                when {
                    !response.isSuccessful -> Result.Err(httpMessage(response.code()), response.code())
                    else -> Result.Ok(response.body()?.data.orEmpty())
                }
            } catch (e: Exception) {
                Result.Err(e.message ?: "Network error")
            }
        }
    }

    fun signIn(mobile: String) {
        tokenStore.mobile = mobile
    }

    fun signOut() = tokenStore.clear()

    private suspend fun <T> call(block: suspend () -> Response<ApiEnvelope<T>>): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                val response = block()
                val body = response.body()
                val payload = body?.payload
                when {
                    !response.isSuccessful -> Result.Err(httpMessage(response.code()), response.code())
                    payload != null -> Result.Ok(payload)
                    else -> Result.Err(body?.message ?: "Empty response from Ola")
                }
            } catch (e: Exception) {
                Result.Err(e.message ?: "Network error")
            }
        }
}

private fun prettyJson(raw: String): String = try {
    val element = com.google.gson.JsonParser.parseString(raw)
    com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(element)
} catch (_: Exception) {
    raw
}

private fun httpMessage(code: Int): String = when (code) {
    401 -> "Session expired. Sign in again."
    403 -> "Ola refused this device or token."
    429 -> "Rate limited by Ola. Wait a moment."
    in 500..599 -> "Ola service error ($code)."
    else -> "Request failed ($code)."
}

inline fun <T, R> Result<T>.map(transform: (T) -> R): Result<R> = when (this) {
    is Result.Ok -> Result.Ok(transform(value))
    is Result.Err -> this
}
