package com.ola.companion.data.model

import com.google.gson.annotations.SerializedName

/** Mirrors RideHistorySearchRequest / RideHistorySearchCriteriaReq in the shipped app. */
data class RideHistorySearchRequest(
    @SerializedName("pagination") val pagination: RidePagination? = RidePagination(),
    @SerializedName("searchCriteria") val searchCriteria: List<RideSearchCriteria> = emptyList(),
)

data class RidePagination(
    @SerializedName("limit") val limit: Int = 20,
    @SerializedName("offset") val offset: Int = 0,
    @SerializedName("total") val total: Int? = null,
)

data class RideSearchCriteria(
    @SerializedName("key") val key: String,
    @SerializedName("operator") val operator: String,
    @SerializedName("value") val value: Any,
)

data class RideHistoryResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: RideHistoryData? = null,
    @SerializedName("result") val result: RideHistoryData? = null,
) {
    val payload: RideHistoryData? get() = data ?: result
}

data class RideHistoryData(
    @SerializedName("isPrimaryRequest") val isPrimaryRequest: Boolean? = null,
    @SerializedName("pagination") val pagination: RidePagination? = null,
    @SerializedName("rideHistory") val rideHistory: List<RideRecord>? = null,
)

data class RideRecord(
    @SerializedName("rideId") val rideId: String? = null,
    @SerializedName("startTime") val startTime: Long? = null,
    @SerializedName("distance") val distance: Double? = null,
    @SerializedName("averageSpeed") val averageSpeed: Double? = null,
    @SerializedName("averageEfficiency") val averageEfficiency: Double? = null,
    @SerializedName("routeSnapshot") val routeSnapshot: String? = null,
    @SerializedName("routeSnapshotDarkMode") val routeSnapshotDarkMode: String? = null,
    @SerializedName("userName") val userName: String? = null,
    @SerializedName("secondaryUserRide") val secondaryUserRide: Boolean? = null,
)

data class AllTimeRideStats(
    @SerializedName("totalDistance") val totalDistance: Double? = null,
    @SerializedName("totalRides") val totalRides: Int? = null,
    @SerializedName("totalDuration") val totalDuration: Long? = null,
    @SerializedName("topSpeed") val topSpeed: Double? = null,
)

data class Achievement(
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    @SerializedName("achievedOn") val achievedOn: String? = null,
    @SerializedName("isAchieved") val isAchieved: Boolean? = null,
)

data class DailyRideDetail(
    @SerializedName("dayLevelDistance") val distance: Double? = null,
    @SerializedName("dayAverageSpeed") val averageSpeed: Double? = null,
    @SerializedName("dayTopSpeed") val topSpeed: Double? = null,
    @SerializedName("dayLevelEfficiency") val efficiency: Double? = null,
    @SerializedName("dayRegen") val regen: Double? = null,
    @SerializedName("daySocUsage") val socUsage: Double? = null,
    @SerializedName("vin") val vin: String? = null,
)

data class BatteryConsumptionStats(
    @SerializedName("summary") val summary: BatteryConsumptionSummary? = null,
    @SerializedName("variant") val variant: String? = null,
    @SerializedName("lastUpdatedTime") val lastUpdated: String? = null,
)

data class BatteryConsumptionSummary(
    @SerializedName("avgEfficiencyInWH") val avgEfficiencyWh: Double? = null,
    @SerializedName("batteryConsumed") val batteryConsumed: Double? = null,
    @SerializedName("distanceEcoInKM") val distanceEco: Double? = null,
    @SerializedName("distanceHyperInKM") val distanceHyper: Double? = null,
    @SerializedName("distanceNormalInKM") val distanceNormal: Double? = null,
    @SerializedName("distanceSportInKM") val distanceSport: Double? = null,
    @SerializedName("spanInKM") val spanKm: Double? = null,
)

/** Response of places get_by_layers (HyperCharger map layer). */
data class ChargerPlaces(
    @SerializedName("data") val data: List<ChargerPlace>? = null,
    @SerializedName("meta") val meta: ChargerMeta? = null,
)

data class ChargerMeta(
    @SerializedName("current_page") val currentPage: Int? = null,
    @SerializedName("total_pages") val totalPages: Int? = null,
    @SerializedName("limit_per_page") val limitPerPage: Int? = null,
)

data class ChargerPlace(
    @SerializedName("hcId") val chargerId: String? = null,
    @SerializedName("chargerType") val chargerType: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("estimatedWaitTimeInMinutes") val waitMinutes: Int? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("address") val address: String? = null,
)
