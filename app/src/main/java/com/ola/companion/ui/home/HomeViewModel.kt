package com.ola.companion.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ola.companion.data.OlaRepository
import com.ola.companion.data.Result
import com.ola.companion.notify.ScooterAlerts
import com.ola.companion.widget.ScooterWidgetProvider
import com.ola.companion.widget.WidgetSnapshot
import com.ola.companion.data.model.ScooterInfo
import com.ola.companion.data.model.ScooterStatus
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
    val noVehicle: Boolean = false,
    val chargeLimit: Int = 90,
) {
    val locked: Boolean get() = !status?.lockStatus.equals("UNLOCKED", ignoreCase = true)
}

class HomeViewModel(private val repo: OlaRepository, private val appContext: Context) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState(chargeLimit = repo.chargeLimit))
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    fun setChargeLimit(percent: Int) {
        repo.chargeLimit = percent
        _state.update { it.copy(chargeLimit = repo.chargeLimit) }
        _state.value.status?.let { live ->
            ScooterAlerts.process(appContext, live, repo.chargeLimit, _state.value.info?.vehicleName)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, noVehicle = false) }
            val status = repo.scooterStatus()
            val info = repo.scooterInfo()
            val statusErr = (status as? Result.Err)?.message
            val noVehicle = statusErr?.contains("No scooter", ignoreCase = true) == true
            _state.update {
                it.copy(
                    loading = false,
                    status = (status as? Result.Ok)?.value ?: it.status,
                    info = (info as? Result.Ok)?.value ?: it.info,
                    noVehicle = noVehicle,
                    error = if (noVehicle) null else statusErr,
                )
            }
            (status as? Result.Ok)?.value?.let { live ->
                val vehicle = (info as? Result.Ok)?.value
                ScooterAlerts.process(appContext, live, repo.chargeLimit, vehicle?.vehicleName)
                WidgetSnapshot.write(appContext, live, vehicle)
                ScooterWidgetProvider.refresh(appContext)
            }
        }
    }

    fun setDriveMode(mode: String) {
        viewModelScope.launch {
            repo.setDriveMode(mode)
            _state.update { s -> s.copy(status = s.status?.copy(vehicleMode = mode)) }
        }
    }

    fun toggleLock() {
        val current = _state.value
        if (current.busyCommand) return
        val lockTarget = !current.locked
        viewModelScope.launch {
            _state.update { it.copy(busyCommand = true) }
            val result = repo.toggleLock(lockTarget)
            _state.update { s ->
                val newStatus = if (result is Result.Ok) {
                    s.status?.copy(lockStatus = if (lockTarget) "LOCKED" else "UNLOCKED")
                } else {
                    s.status
                }
                s.copy(
                    status = newStatus,
                    busyCommand = false,
                    error = (result as? Result.Err)?.message ?: s.error,
                )
            }
        }
    }
}
