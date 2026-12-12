package com.ola.companion.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ola.companion.data.OlaRepository
import com.ola.companion.data.Result
import com.ola.companion.data.model.ModeRestriction
import com.ola.companion.data.model.ScooterInfo
import com.ola.companion.data.model.ScooterStatus
import com.ola.companion.notify.ScooterAlerts
import com.ola.companion.ui.theme.DriveMode
import com.ola.companion.widget.ScooterWidgetProvider
import com.ola.companion.widget.WidgetSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val status: ScooterStatus? = null,
    val info: ScooterInfo? = null,
    val error: String? = null,
    val busyCommand: Boolean = false,
    val commandMessage: String? = null,
    val confirmUnlock: Boolean = false,
    val noVehicle: Boolean = false,
    val chargeLimit: Int = 90,
    val previewMode: DriveMode? = null,
    // Ride-mode limits (the real RIDE_RESTRICTIONS / MODE Sport-Hyper lock).
    val modeLimits: ModeRestriction? = null,
    val modeLimitsLoading: Boolean = false,
    val modeLimitsBusy: Boolean = false,
    val modeLimitsShared: Boolean = false,
    val hyperCapable: Boolean = true,
    val hasModePassword: Boolean = false,
) {
    val locked: Boolean? get() = status?.isLocked
    val online: Boolean get() = status?.connected == true
    val trunkOpen: Boolean? get() = status?.isTrunkOpen
    val alarmActive: Boolean get() = status?.isTampered == true || status?.isFallDetected == true

    /** Lock/unlock is offered only when the state is known and the scooter is online. */
    val canToggleLock: Boolean get() =
        !loading && !busyCommand && !noVehicle && error == null && online && locked != null

    /** Other commands (trunk, find) need the scooter online and nothing else in flight. */
    val canCommand: Boolean get() =
        !loading && !busyCommand && !noVehicle && error == null && online
}

class HomeViewModel(private val repo: OlaRepository, private val appContext: Context) : ViewModel() {

    private val modePreview = ModePreviewSettings(appContext)
    private val modeLock = ModeLockStore(appContext)
    private val vehicleId = repo.activeVehicleId
    private var refreshJob: Job? = null
    private var modeLimitsLoaded = false
    private val _state = MutableStateFlow(
        HomeUiState(
            chargeLimit = repo.chargeLimit,
            previewMode = modePreview.mode,
            hasModePassword = modeLock.hasPassword,
        ),
    )
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    fun setChargeLimit(percent: Int) {
        repo.chargeLimit = percent
        _state.update { it.copy(chargeLimit = repo.chargeLimit) }
        if (vehicleId == null || vehicleId != repo.activeVehicleId) return
        _state.value.status?.let { live ->
            ScooterAlerts.process(appContext, vehicleId, live, repo.chargeLimit, _state.value.info?.vehicleName)
        }
    }

    fun refresh() {
        if (_state.value.busyCommand) return
        if (vehicleId == null) {
            _state.update { it.copy(loading = false, noVehicle = true) }
            return
        }
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (vehicleId != repo.activeVehicleId) return@launch
            _state.update { it.copy(loading = true, error = null, noVehicle = false) }
            val status = repo.scooterStatus()
            val info = repo.scooterInfo()
            ensureActive()
            if (vehicleId != repo.activeVehicleId) return@launch
            val statusErr = (status as? Result.Err)?.message
            val noVehicle = statusErr?.contains("No scooter", ignoreCase = true) == true
            _state.update {
                it.copy(
                    loading = false,
                    status = (status as? Result.Ok)?.value ?: it.status.takeUnless { noVehicle },
                    info = (info as? Result.Ok)?.value ?: it.info.takeUnless { noVehicle },
                    noVehicle = noVehicle,
                    error = if (noVehicle) null else statusErr,
                )
            }
            if (status is Result.Ok) {
                val vehicle = (info as? Result.Ok)?.value
                ScooterAlerts.process(appContext, vehicleId, status.value, repo.chargeLimit, vehicle?.vehicleName)
                WidgetSnapshot.write(appContext, vehicleId, status.value, vehicle)
                ScooterWidgetProvider.refresh(appContext)
            }
        }
    }

    /** Cosmetic: chooses which mode's estimated range the app shows. */
    fun selectPreviewMode(mode: DriveMode) {
        modePreview.select(mode)
        _state.update { it.copy(previewMode = modePreview.mode) }
    }

    // --- Ride-mode limits (real RIDE_RESTRICTIONS / MODE) ---

    /** Loads the current Sport/Hyper allowance once; [force] retries after an error. */
    fun loadModeLimits(force: Boolean = false) {
        val id = vehicleId ?: return
        if (_state.value.modeLimitsLoading) return
        if (modeLimitsLoaded && !force) return
        _state.update { it.copy(modeLimitsLoading = true, hasModePassword = modeLock.hasPassword) }
        viewModelScope.launch {
            // Resolve ownership/variant from discovery first: on a cold start the
            // in-memory vehicle list is empty, and we must not expose owner-only
            // controls on a shared vehicle because we simply haven't looked yet.
            if (repo.knownVehicles().none { it.id == id }) repo.linkedVehicles()
            if (vehicleId != repo.activeVehicleId) return@launch
            val shared = repo.activeVehicleShared()
            _state.update { it.copy(modeLimitsShared = shared, hyperCapable = repo.activeVehicleHyperCapable()) }
            // The REST path only works for the primary owner; shared vehicles stay read-only.
            if (shared) {
                modeLimitsLoaded = true
                _state.update { it.copy(modeLimitsLoading = false) }
                return@launch
            }
            val result = repo.modeRestriction(id)
            if (vehicleId != repo.activeVehicleId) return@launch
            modeLimitsLoaded = true
            _state.update {
                it.copy(
                    modeLimitsLoading = false,
                    modeLimits = (result as? Result.Ok)?.value ?: it.modeLimits,
                    commandMessage = (result as? Result.Err)?.message ?: it.commandMessage,
                )
            }
        }
    }

    /**
     * Allow or block Sport/Hyper on the scooter. The caller gates this with the
     * app password (see [verifyModePassword]) before invoking it.
     */
    fun setModeLimits(allowSport: Boolean, allowHyper: Boolean) {
        val id = vehicleId ?: return
        if (repo.activeVehicleShared() || _state.value.modeLimitsBusy) return
        _state.update { it.copy(modeLimitsBusy = true, commandMessage = null) }
        viewModelScope.launch {
            try {
                val result = repo.setModeRestriction(id, allowSport, allowHyper)
                if (vehicleId != repo.activeVehicleId) return@launch
                when (result) {
                    is Result.Ok -> _state.update {
                        it.copy(
                            modeLimits = result.value,
                            commandMessage = if (result.value.pushed) {
                                "Ride-mode limits applied to the scooter."
                            } else {
                                "Saved. It will apply when the scooter is online."
                            },
                        )
                    }
                    is Result.Err -> _state.update { it.copy(commandMessage = result.message) }
                }
            } finally {
                if (vehicleId == repo.activeVehicleId) _state.update { it.copy(modeLimitsBusy = false) }
            }
        }
    }

    /** True if the password is correct, or if none is set. */
    suspend fun verifyModePassword(password: String): Boolean = modeLock.verify(password)

    suspend fun setModePassword(password: String): String? =
        modeLock.setPassword(password).also { _state.update { s -> s.copy(hasModePassword = modeLock.hasPassword) } }

    suspend fun clearModePassword(password: String): String? =
        modeLock.clearPassword(password).also { _state.update { s -> s.copy(hasModePassword = modeLock.hasPassword) } }

    fun dismissCommandMessage(message: String) {
        _state.update { if (it.commandMessage == message) it.copy(commandMessage = null) else it }
    }

    /**
     * FAB / lock tile entry point. Unlocking asks for confirmation first (as the
     * original does); locking proceeds directly.
     */
    fun toggleLock() {
        val current = _state.value
        val locked = current.locked ?: return
        if (!current.canToggleLock) return
        if (locked) _state.update { it.copy(confirmUnlock = true) } else performLockToggle(true)
    }

    fun confirmUnlock() {
        _state.update { it.copy(confirmUnlock = false) }
        performLockToggle(false)
    }

    fun dismissUnlockConfirm() = _state.update { it.copy(confirmUnlock = false) }

    private fun performLockToggle(target: Boolean) {
        if (vehicleId == null || vehicleId != repo.activeVehicleId) return
        runCommand {
            val result = if (target) repo.lock(vehicleId) else repo.unlock(vehicleId)
            ensureActive()
            if (vehicleId != repo.activeVehicleId) return@runCommand
            if (result is Result.Err) {
                _state.update { it.copy(commandMessage = result.message) }
                return@runCommand
            }
            val confirmed = confirmLock(target)
            if (vehicleId != repo.activeVehicleId) return@runCommand
            val message = when {
                confirmed?.isLocked == target -> if (target) "Scooter locked." else "Scooter unlocked."
                else -> "Request sent. The scooter hasn’t confirmed it yet."
            }
            _state.update { it.copy(status = confirmed ?: it.status, commandMessage = message) }
            confirmed?.let { pushWidget(it) }
        }
    }

    fun openTrunk() {
        if (vehicleId == null || vehicleId != repo.activeVehicleId) return
        if (!_state.value.canCommand) return
        runCommand {
            val result = repo.openTrunk(vehicleId)
            ensureActive()
            if (vehicleId != repo.activeVehicleId) return@runCommand
            _state.update {
                it.copy(
                    commandMessage = if (result is Result.Err) result.message
                    else "Boot-open request sent. Open it within reach of the scooter.",
                )
            }
        }
    }

    fun findScooter(hornAndLights: Boolean) {
        if (vehicleId == null || vehicleId != repo.activeVehicleId) return
        if (!_state.value.canCommand) return
        runCommand {
            val result = repo.findScooter(hornAndLights, vehicleId)
            ensureActive()
            if (vehicleId != repo.activeVehicleId) return@runCommand
            _state.update {
                it.copy(
                    commandMessage = when {
                        result is Result.Err -> result.message
                        hornAndLights -> "Sounding the horn and flashing the lights."
                        else -> "Flashing the lights."
                    },
                )
            }
        }
    }

    fun deactivateAlarm() {
        if (vehicleId == null || vehicleId != repo.activeVehicleId) return
        if (_state.value.busyCommand || !_state.value.alarmActive) return
        val fall = _state.value.status?.isFallDetected == true
        runCommand {
            val result = repo.deactivateAlarm(fall, vehicleId)
            ensureActive()
            if (vehicleId != repo.activeVehicleId) return@runCommand
            if (result is Result.Err) {
                _state.update { it.copy(commandMessage = result.message) }
            } else {
                val polled = (repo.scooterStatus() as? Result.Ok)?.value
                _state.update { it.copy(status = polled ?: it.status, commandMessage = "Alarm deactivated.") }
            }
        }
    }

    /** Runs a single command with the busy flag held; blocks concurrent commands. */
    private fun runCommand(block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) {
        if (_state.value.busyCommand) return
        _state.update { it.copy(busyCommand = true, commandMessage = null) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(busyCommand = false) }
            }
        }
    }

    /**
     * Polls the status until the scooter reports the requested lock state or ~45s
     * elapse (the original's window). First check after 3s, then every 5s. Reflects
     * each poll in the UI so the tile tracks reality. Returns the last status seen.
     */
    private suspend fun confirmLock(target: Boolean): ScooterStatus? {
        val deadlineMs = System.currentTimeMillis() + 45_000
        var last: ScooterStatus? = _state.value.status
        kotlinx.coroutines.delay(3_000)
        while (System.currentTimeMillis() < deadlineMs) {
            if (vehicleId == null || vehicleId != repo.activeVehicleId) return last
            val polled = (repo.scooterStatus() as? Result.Ok)?.value
            if (polled != null) {
                last = polled
                _state.update { it.copy(status = polled) }
                if (polled.isLocked == target) return polled
            }
            kotlinx.coroutines.delay(5_000)
        }
        return last
    }

    private fun pushWidget(status: ScooterStatus) {
        val id = vehicleId ?: return
        WidgetSnapshot.write(appContext, id, status, _state.value.info)
        ScooterWidgetProvider.refresh(appContext)
    }
}
