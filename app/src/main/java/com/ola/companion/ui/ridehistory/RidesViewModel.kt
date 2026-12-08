package com.ola.companion.ui.ridehistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ola.companion.data.OlaRepository
import com.ola.companion.data.Result
import com.ola.companion.data.model.BatteryConsumptionSummary
import com.ola.companion.data.model.RideRecord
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
)

class RidesViewModel(private val repo: OlaRepository) : ViewModel() {

    private val _state = MutableStateFlow(RidesUiState())
    val state: StateFlow<RidesUiState> = _state.asStateFlow()

    private val stamp = SimpleDateFormat("EEE, d MMM · h:mm a", Locale.ENGLISH)

    init {
        load()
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
