package com.ola.companion.data

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.ola.companion.data.api.AuthApi
import com.ola.companion.data.api.MapsApi
import com.ola.companion.data.api.OlaApi
import com.ola.companion.data.api.TokenExchangeApi
import com.ola.companion.data.model.AllTimeRideStats
import com.ola.companion.data.model.ApiEnvelope
import com.ola.companion.data.model.BatteryConsumptionSummary
import com.ola.companion.data.model.ChargerPlace
import com.ola.companion.data.model.CreateModeRestrictionRequest
import com.ola.companion.data.model.ModeRestriction
import com.ola.companion.data.model.ModeRestrictionDetails
import com.ola.companion.data.model.OemTokenData
import com.ola.companion.data.model.RideHistorySearchRequest
import com.ola.companion.data.model.RidePagination
import com.ola.companion.data.model.RideRecord
import com.ola.companion.data.model.RideSearchCriteria
import com.ola.companion.data.model.ScooterInfo
import com.ola.companion.data.model.UpdateModeRestrictionRequest
import com.ola.companion.data.model.ScooterPosition
import com.ola.companion.data.model.ScooterStatus
import com.ola.companion.data.model.VehicleProfile
import com.ola.companion.data.model.InitiateLoginRequest
import com.ola.companion.data.model.OemTokenExchangeRequest
import com.ola.companion.data.model.InitiateLoginResponse
import com.ola.companion.data.model.VerifyOtpRequest
import com.ola.companion.data.model.VerifyOtpResponse
import com.ola.companion.data.model.initialVehicle
import com.ola.companion.data.model.vehicleProfiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.util.UUID

sealed interface Result<out T> {
    data class Ok<T>(val value: T) : Result<T>
    data class Err(val message: String, val code: Int? = null) : Result<Nothing>
}

private const val INIT_ATTEMPTS = 3
private val vehicleChanged = Result.Err("Selected scooter changed. Try again.")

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

    val isLive: Boolean get() = tokenStore.isLoggedIn()

    val activeVehicleId: String? get() = tokenStore.vehicleSession().vehicleId

    private val vehicleDiscoveryMutex = Mutex()
    @Volatile private var discoveredVehicles: LinkedVehicles? = null

    // Fire-and-forget background work (best-effort server logout, etc).
    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private data class LinkedVehicles(val sessionVersion: Long, val profiles: List<VehicleProfile>)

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
            val sessionVersion = tokenStore.vehicleSession().version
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
                if (!response.isSuccessful) {
                    return@withContext Result.Err(httpMessage(response.code()), response.code())
                }
                val body = response.body() ?: return@withContext Result.Err("Empty sign-in response")
                val status = body.status
                if (status != null && !status.equals("SUCCESS", ignoreCase = true)) {
                    return@withContext Result.Err(body.text ?: "Couldn’t verify the code. Try again.")
                }
                val session = body.session
                    ?: return@withContext Result.Err(messageForNextScreen(body.nextScreen, body.text))
                val sessionId = session.id?.takeUnless(String::isBlank)
                    ?: return@withContext Result.Err("Sign-in returned no session ID")
                val refreshToken = session.refreshToken?.takeUnless(String::isBlank)
                    ?: return@withContext Result.Err("Sign-in returned no refresh token")

                when (val exchange = exchangeForOemToken(sessionId, refreshToken)) {
                    is Result.Ok -> {
                        if (tokenStore.saveAuthenticatedSession(sessionVersion, mobile, session, exchange.value)) {
                            clearVehicleCache()
                            Result.Ok(body)
                        } else {
                            Result.Err("Sign-in changed. Try again.")
                        }
                    }
                    is Result.Err -> exchange
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.Err(e.message ?: "Network error")
            }
        }

    /** Registers this device, then trades the Ola session for the OEM JWT. */
    private suspend fun exchangeForOemToken(sessionId: String, refreshToken: String): Result<OemTokenData> =
        try {
            runCatching { tokenExchangeApi.registerDevice() }.onFailure {
                if (it is CancellationException) throw it
            }
            val response = tokenExchangeApi.exchangeOemToken(
                OemTokenExchangeRequest(olaRefreshToken = refreshToken, olaAuthToken = sessionId),
            )
            val data = response.body()?.data
            when {
                !response.isSuccessful -> Result.Err(httpMessage(response.code()), response.code())
                data != null && !data.oemAuthToken.isNullOrBlank() -> Result.Ok(data)
                else -> Result.Err("Token exchange returned no oem_auth_token")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Err(e.message ?: "Token exchange failed")
        }

    suspend fun scooterStatus(): Result<ScooterStatus> = readSelectedVehicle(::fetchScooterStatus)

    private suspend fun fetchScooterStatus(session: VehicleSession): Result<ScooterStatus> =
        call { api.scooterStatus(session) }

    suspend fun lastReportedScooterLocation(): Result<ScooterPosition?> {
        val session = tokenStore.vehicleSession()
        if (!session.hasToken) return Result.Err("Sign in to see your scooter’s location.")
        if (session.vehicleId == null) return Result.Err("Select a scooter to see its location.")

        val status = fetchScooterStatus(session)
        if (tokenStore.vehicleSession() != session) {
            return Result.Err("The selected scooter or session changed. Refresh the location.")
        }
        return when (status) {
            is Result.Ok -> Result.Ok(ScooterPosition.fromStatus(status.value))
            is Result.Err -> Result.Err(
                if (status.code == 401) httpMessage(401) else "Couldn’t load the scooter’s location.",
                status.code,
            )
        }
    }

    @Volatile private var cachedInfo: Pair<VehicleSession, ScooterInfo>? = null

    suspend fun scooterInfo(): Result<ScooterInfo> = readSelectedVehicle(::fetchScooterInfo)

    private suspend fun fetchScooterInfo(session: VehicleSession): Result<ScooterInfo> =
        call { api.scooterInfo(session) }.also { result ->
            if (result is Result.Ok && session == tokenStore.vehicleSession()) {
                cachedInfo = session to result.value
            }
        }

    var chargeLimit: Int
        get() = tokenStore.chargeLimitPercent
        set(value) { tokenStore.chargeLimitPercent = value.coerceIn(50, 100) }

    /**
     * Ride-stats search returns nothing without these two filters; the shipped
     * app sends the vehicle's variant number and colour (RideStatsRepoImpl).
     */
    private suspend fun rideCriteria(session: VehicleSession): List<RideSearchCriteria> {
        val info = cachedInfo?.takeIf { it.first == session }?.second ?: (fetchScooterInfo(session) as? Result.Ok)?.value
        return buildList {
            info?.vehicleVariantNumber?.let { add(RideSearchCriteria("scooterVariant", "equals", it.toString())) }
            info?.vehicleColor?.takeIf { it.isNotBlank() }?.let { add(RideSearchCriteria("scooterColor", "equals", it)) }
        }
    }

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

    suspend fun linkedVehicles(): Result<List<VehicleProfile>> = withContext(Dispatchers.IO) {
        vehicleDiscoveryMutex.withLock { loadLinkedVehicles(tokenStore.vehicleSession()) }
    }

    internal fun suggestedVehicle(): VehicleProfile? {
        val session = tokenStore.vehicleSession()
        val discovery = discoveredVehicles?.takeIf { it.sessionVersion == session.version } ?: return null
        return discovery.profiles.initialVehicle(tokenStore.preferredVehicleId(session.version))
    }

    fun selectVehicle(profile: VehicleProfile): Result<Unit> {
        val discovery = discoveredVehicles
        // A profile belongs to the particular authenticated discovery that supplied it.
        if (discovery == null || discovery.profiles.none { it === profile }) {
            return Result.Err("Reload the linked vehicles and try again.")
        }
        return if (tokenStore.saveVehicle(discovery.sessionVersion, profile)) {
            // Drop the previous scooter's per-vehicle cache so reads don't briefly
            // show the old vehicle's info after a switch.
            cachedInfo = null
            Result.Ok(Unit)
        } else {
            Result.Err("Sign-in changed. Reload the linked vehicles and try again.")
        }
    }

    /** Current selectable vehicles for the active session, if already discovered. */
    fun knownVehicles(): List<VehicleProfile> {
        val session = tokenStore.vehicleSession()
        return discoveredVehicles?.takeIf { it.sessionVersion == session.version }?.profiles.orEmpty()
    }

    /** Emits when a token refresh failed and the UI must route back to login. */
    val forcedLogout get() = tokenStore.forcedLogout

    /** Vehicle IDs come from the current account's order list. */
    suspend fun ensureVehicle(): Result<String> {
        activeVehicleId?.let { return Result.Ok(it) }
        return withContext(Dispatchers.IO) {
            vehicleDiscoveryMutex.withLock {
                val session = tokenStore.vehicleSession()
                session.vehicleId?.let { return@withLock Result.Ok(it) }
                val discovery = discoveredVehicles?.takeIf { it.sessionVersion == session.version }
                val profiles = discovery?.let { Result.Ok(it.profiles) } ?: loadLinkedVehicles(session)
                when (profiles) {
                    is Result.Err -> profiles
                    is Result.Ok -> {
                        val vehicle = profiles.value.initialVehicle(tokenStore.preferredVehicleId(session.version))
                        when {
                            profiles.value.isEmpty() -> Result.Err("No scooter linked to this account")
                            vehicle == null -> Result.Err("Choose a scooter from your linked vehicles.")
                            tokenStore.saveVehicle(session.version, vehicle) -> Result.Ok(vehicle.id)
                            else -> Result.Err("Sign-in changed. Try again.")
                        }
                    }
                }
            }
        }
    }

    private suspend fun loadLinkedVehicles(session: VehicleSession): Result<List<VehicleProfile>> {
        discoveredVehicles = null
        if (!session.hasToken) return Result.Err("Sign in to see your linked vehicles.")
        return try {
            val response = api.ordersInfo(session.copy(vehicleId = null))
            if (!response.isSuccessful) return Result.Err(httpMessage(response.code()), response.code())
            if (session.version != tokenStore.vehicleSession().version) {
                return Result.Err("Sign-in changed. Reload the linked vehicles and try again.")
            }
            val profiles = response.body()?.data?.vehicleProfiles().orEmpty()
            discoveredVehicles = LinkedVehicles(session.version, profiles)
            Result.Ok(profiles.toList())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Err(e.message ?: "Network error")
        }
    }

    private suspend fun <T> readSelectedVehicle(request: suspend (VehicleSession) -> Result<T>): Result<T> {
        val version = tokenStore.vehicleSession().version
        val selectedId = when (val selection = ensureVehicle()) {
            is Result.Err -> return selection
            is Result.Ok -> selection.value
        }
        val session = tokenStore.vehicleSession()
        if (session.version != version || session.vehicleId != selectedId) return vehicleChanged
        val result = request(session)
        return if (session == tokenStore.vehicleSession()) result else vehicleChanged
    }

    // --- Remote commands (POST /v1/commander/issuecommand, POST v1/users/actions) ---

    suspend fun lock(vehicleId: String): Result<Unit> =
        issueCommand(vehicleId, com.ola.companion.data.model.ScooterCommand.LOCK)

    suspend fun unlock(vehicleId: String): Result<Unit> =
        issueCommand(vehicleId, com.ola.companion.data.model.ScooterCommand.UNLOCK)

    suspend fun openTrunk(vehicleId: String): Result<Unit> =
        issueCommand(vehicleId, com.ola.companion.data.model.ScooterCommand.OPEN_TRUNK)

    private suspend fun issueCommand(
        vehicleId: String,
        command: com.ola.companion.data.model.ScooterCommand,
    ): Result<Unit> = readSelectedVehicle { session ->
        if (session.vehicleId != vehicleId) vehicleChanged
        else sendCommand(session) { api.issueCommand(command.toRequest(), session) }
    }

    /** Find my scooter: blink lights, or horn + lights. Works over the cloud. */
    suspend fun findScooter(hornAndLights: Boolean, vehicleId: String): Result<Unit> =
        readSelectedVehicle { session ->
            if (session.vehicleId != vehicleId) vehicleChanged
            else sendCommand(session) {
                api.vehicleAction(
                    com.ola.companion.data.model.VehicleActionRequest(
                        action = if (hornAndLights) "SPEAKER_AND_FLASH_BLINKERS_ON" else "BLINK_LIGHTS_COMMAND",
                        actionType = "ON",
                    ),
                    session,
                )
            }
        }

    /** Silence a tamper or fall alarm. */
    suspend fun deactivateAlarm(fall: Boolean, vehicleId: String): Result<Unit> =
        readSelectedVehicle { session ->
            if (session.vehicleId != vehicleId) vehicleChanged
            else sendCommand(session) {
                api.vehicleAction(
                    com.ola.companion.data.model.VehicleActionRequest(
                        action = "DEACTIVATE_ALARM",
                        actionType = if (fall) "FALL" else "TAMPERED",
                    ),
                    session,
                )
            }
        }

    // --- Ride-mode limits (RIDE_RESTRICTIONS / MODE) ---

    /**
     * Whether the active scooter's variant can do Hyper at all. Unknown (info not
     * loaded) returns true so the control shows; the server still enforces.
     */
    fun activeVehicleHyperCapable(): Boolean {
        val variant = cachedInfo?.second?.vehicleVariantNumber ?: return true
        return variant in HYPER_CAPABLE_VARIANTS
    }

    /**
     * Ride-mode limits can only be written by the scooter's primary owner. Prefers
     * fresh discovery, but falls back to the bit persisted at selection so a cold
     * start (discovery not yet reloaded) cannot mistakenly expose owner-only writes.
     */
    fun activeVehicleShared(): Boolean {
        val id = activeVehicleId ?: return false
        knownVehicles().firstOrNull { it.id == id }?.let { return it.isShared }
        return tokenStore.selectedVehicleShared
    }

    /** Current Sport/Hyper allowance from RIDE_RESTRICTIONS; UNSET if never configured. */
    suspend fun modeRestriction(vehicleId: String): Result<ModeRestriction> = readSelectedVehicle { session ->
        if (session.vehicleId != vehicleId) {
            vehicleChanged
        } else {
            withContext(Dispatchers.IO) {
                try {
                    val response = api.rideRestrictions(vehicleId, session)
                    if (response.isSuccessful) {
                        Result.Ok(ModeRestriction.from(response.body()))
                    } else {
                        val text = runCatching { response.errorBody()?.string() }.getOrNull()?.let(::parseDisplayMessage)
                        Result.Err(commandErrorMessage(response.code(), text), response.code())
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.Err(e.message ?: "Network error")
                }
            }
        }
    }

    /**
     * Allow/block Sport and Hyper on the scooter (the only real mode lock). Learns
     * the current requestId, creates or updates, then polls until the scooter
     * reports PUSHED or [MODE_PUSH_TIMEOUT_MS] elapses. Hyper implies Sport.
     */
    suspend fun setModeRestriction(
        vehicleId: String,
        allowSport: Boolean,
        allowHyper: Boolean,
    ): Result<ModeRestriction> = readSelectedVehicle { session ->
        if (session.vehicleId != vehicleId) {
            vehicleChanged
        } else {
            val sport = allowSport || allowHyper
            val hyper = allowHyper
            val details = ModeRestrictionDetails(isSportsModeEnabled = sport, isHyperModeEnabled = hyper)
            withContext(Dispatchers.IO) {
                try {
                    // 1. Learn the current requestId (empty -> create, else update).
                    val existing = runCatching { api.rideRestrictions(vehicleId, session) }.getOrNull()
                        ?.takeIf { it.isSuccessful }?.body()
                    val requestId = ModeRestriction.from(existing).requestId

                    // 2. Create or update.
                    val write = if (requestId == null) {
                        api.createModeRestriction(
                            CreateModeRestrictionRequest(details = details, secondaryProfileId = vehicleId),
                            session,
                        )
                    } else {
                        api.updateModeRestriction(
                            UpdateModeRestrictionRequest(details = details, secondaryProfileId = vehicleId, requestId = requestId),
                            session,
                        )
                    }
                    if (!write.isSuccessful) {
                        val text = runCatching { write.errorBody()?.string() }.getOrNull()?.let(::parseDisplayMessage)
                        return@withContext Result.Err(commandErrorMessage(write.code(), text), write.code())
                    }

                    // 3. Poll until the MODE item is present AND PUSHED (first poll
                    // after 5s), capped. Until then keep the intended-but-pending state:
                    // an absent/empty MODE item right after a write means "not yet
                    // propagated", never "applied and cleared".
                    var last = ModeRestriction(
                        configured = true, allowSport = sport, allowHyper = hyper, requestId = requestId, pushed = false,
                    )
                    val deadline = System.currentTimeMillis() + MODE_PUSH_TIMEOUT_MS
                    while (System.currentTimeMillis() < deadline) {
                        delay(5_000)
                        if (tokenStore.vehicleSession() != session) return@withContext vehicleChanged
                        val polled = runCatching { api.rideRestrictions(vehicleId, session) }.getOrNull()
                            ?.takeIf { it.isSuccessful }?.body() ?: continue
                        val parsed = ModeRestriction.from(polled)
                        if (parsed.configured) {
                            last = parsed
                            if (parsed.pushed) break
                        }
                    }
                    Result.Ok(last)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.Err(e.message ?: "Network error")
                }
            }
        }
    }

    /**
     * Success is the HTTP status alone (2xx), as the original decides it. Error
     * mapping mirrors the original: 406 = scooter offline, 409 = conflict, 401 =
     * session, otherwise the server's own message if present.
     */
    private suspend fun sendCommand(
        session: VehicleSession,
        block: suspend () -> Response<okhttp3.ResponseBody>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = block()
            if (response.isSuccessful) {
                Result.Ok(Unit)
            } else {
                val serverText = runCatching { response.errorBody()?.string() }.getOrNull()
                    ?.let(::parseDisplayMessage)
                Result.Err(commandErrorMessage(response.code(), serverText), response.code())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Err(e.message ?: "Network error")
        }
    }

    suspend fun rideHistory(weeks: Int = 10, limit: Int = 40): Result<List<RideRecord>> = readSelectedVehicle { session ->
        withContext(Dispatchers.IO) {
            try {
                val url = dataBaseUrl + "v1/ride-stats/history/search"
                val now = System.currentTimeMillis()
                val week = 7L * 24 * 60 * 60 * 1000
                val day = 24L * 60 * 60 * 1000
                val collected = LinkedHashMap<String, RideRecord>()
                var lastError: Int? = null
                for (i in 0 until weeks) {
                    if (session != tokenStore.vehicleSession()) return@withContext vehicleChanged
                    val start = now - (i + 1) * week
                    val end = now - i * week + day
                    val criteria = listOf(
                        RideSearchCriteria("startTime", "greater_than_equals", start),
                        RideSearchCriteria("startTime", "less_than_equals", end),
                    )
                    val body = com.google.gson.Gson().toJsonTree(
                        RideHistorySearchRequest(pagination = null, searchCriteria = criteria),
                    )
                    val response = api.rawPost(url, body, session)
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
            } catch (e: CancellationException) {
                throw e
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

    suspend fun batteryStats(): Result<BatteryConsumptionSummary> = readSelectedVehicle { session ->
        when (val result = call { api.batteryConsumptionStats(session) }) {
            is Result.Ok -> result.value.summary?.let { Result.Ok(it) } ?: Result.Err("No summary")
            is Result.Err -> result
        }
    }

    suspend fun allTimeRideStats(): Result<AllTimeRideStats> = readSelectedVehicle { session ->
        val criteria = rideCriteria(session)
        if (session != tokenStore.vehicleSession()) return@readSelectedVehicle vehicleChanged
        call { api.allTimeRideStats(RideHistorySearchRequest(searchCriteria = criteria), session) }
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

    fun signOut() {
        // Capture the credentials, wipe locally and synchronously (so the UI shows
        // the sign-in screen immediately), then fire a best-effort server logout.
        // The logout request is untagged and carries the captured token explicitly,
        // so the now-cleared session does not block it.
        val token = tokenStore.oemAuthToken?.takeUnless(String::isBlank)
        val uda = tokenStore.udaUuid
        tokenStore.clearSession()
        clearVehicleCache()
        if (token != null) {
            ioScope.launch { runCatching { api.logout(token, uda) } }
        }
    }

    private fun clearVehicleCache() {
        discoveredVehicles = null
        cachedInfo = null
    }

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
            } catch (e: CancellationException) {
                throw e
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

/**
 * When the OTP verified but the response has no session, the SDK routes to a
 * secondary flow. This app only completes the normal "booking" path, so explain
 * what the number needs instead of showing "no session".
 */
private fun messageForNextScreen(nextScreen: String?, text: String?): String = when (nextScreen?.lowercase()) {
    "verify_ac_flow" -> "This number needs an extra account confirmation step. Complete it in the official Ola app, then sign in here."
    "reactivate_flow" -> "This Ola account is deactivated. Reactivate it in the official Ola app first."
    "pwd_flow" -> "This number requires a password. Sign in through the official Ola app, then try here."
    "signup" -> "No Ola account exists for this number yet. Create one in the official Ola app first."
    "rtf_flow" -> "This account is blocked. Contact Ola support."
    "ivr" -> "This number needs phone verification. Complete it in the official Ola app, then try again."
    else -> text ?: "Sign-in couldn’t be completed for this number."
}

// Variant numbers whose scooters support Hyper (VehicleVariantNumber.isHyperSpeedModeEnabled).
private val HYPER_CAPABLE_VARIANTS = setOf(3, 6, 25, 26, 31, 33, 34)

// How long to wait for the scooter to acknowledge a ride-mode limit (status PUSHED).
private const val MODE_PUSH_TIMEOUT_MS = 30_000L

private fun httpMessage(code: Int): String = when (code) {
    401 -> "Session expired. Sign in again."
    403 -> "Ola refused this device or token."
    429 -> "Rate limited by Ola. Wait a moment."
    in 500..599 -> "Ola service error ($code)."
    else -> "Request failed ($code)."
}

/** Maps a failed command to the message the original app would show. */
private fun commandErrorMessage(code: Int, serverText: String?): String = when (code) {
    406 -> "Your scooter is offline. Try again when it’s connected."
    409 -> "Another command is in progress. Try again in a moment."
    401 -> httpMessage(401)
    else -> serverText?.takeUnless(String::isBlank) ?: httpMessage(code)
}

/** Reads the server's human-facing error text from a Kong error body, leniently. */
private fun parseDisplayMessage(body: String): String? = runCatching {
    val obj = com.google.gson.JsonParser.parseString(body).asJsonObject
    (obj.get("display_message") ?: obj.get("title") ?: obj.get("message"))
        ?.takeIf { it.isJsonPrimitive }?.asString?.takeUnless(String::isBlank)
}.getOrNull()

inline fun <T, R> Result<T>.map(transform: (T) -> R): Result<R> = when (this) {
    is Result.Ok -> Result.Ok(transform(value))
    is Result.Err -> this
}
