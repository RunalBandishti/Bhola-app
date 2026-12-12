package com.ola.companion.ui.ridehistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ola.companion.data.OlaRepository
import com.ola.companion.data.Result
import com.ola.companion.data.model.BatteryConsumptionSummary
import com.ola.companion.data.model.RideRecord
import com.ola.companion.data.model.ScooterPosition
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RidesUiState(
    val loading: Boolean = true,
    val rides: List<RideRecord> = emptyList(),
    val battery: BatteryConsumptionSummary? = null,
    val error: String? = null,
    val location: RideLocationState = RideLocationState.Loading,
)

sealed interface RideLocationState {
    data object Loading : RideLocationState
    data class Unavailable(val message: String) : RideLocationState
    data class Available(val position: ScooterPosition) : RideLocationState
}

class RidesViewModel(private val repo: OlaRepository) : ViewModel() {

    private val _state = MutableStateFlow(RidesUiState())
    val state: StateFlow<RidesUiState> = _state.asStateFlow()

    private val stamp = SimpleDateFormat("EEE, d MMM · h:mm a", Locale.ENGLISH)
    private var locationRequest: Job? = null

    init {
        load()
    }

    fun refreshLocation() {
        if (locationRequest?.isActive == true) return
        locationRequest = viewModelScope.launch {
            _state.update { it.copy(location = RideLocationState.Loading) }
            val location = when (val result = repo.lastReportedScooterLocation()) {
                is Result.Ok -> result.value?.let { RideLocationState.Available(it) }
                    ?: RideLocationState.Unavailable("The scooter hasn’t reported a location.")
                is Result.Err -> RideLocationState.Unavailable(result.message)
            }
            _state.update { it.copy(location = location) }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val rides = repo.rideHistory()
            val battery = repo.batteryStats()
            _state.update {
                it.copy(
                    loading = false,
                    rides = (rides as? Result.Ok)?.value ?: emptyList(),
                    battery = (battery as? Result.Ok)?.value,
                    error = (rides as? Result.Err)?.message,
                )
            }
        }
    }

    fun label(ride: RideRecord): String =
        ride.startTime?.let {
            val ms = if (it < 100_000_000_000L) it * 1000 else it
            stamp.format(Date(ms))
        } ?: "—"
}
