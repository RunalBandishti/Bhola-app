package com.ola.companion.data.api

import com.ola.companion.data.VehicleSession
import com.ola.companion.data.model.Achievement
import com.ola.companion.data.model.AllTimeRideStats
import com.ola.companion.data.model.ApiEnvelope
import com.ola.companion.data.model.BatteryConsumptionStats
import com.ola.companion.data.model.ChargerPlaces
import com.ola.companion.data.model.DailyRideDetail
import com.ola.companion.data.model.RideHistoryResponse
import com.ola.companion.data.model.RideHistorySearchRequest
import com.ola.companion.data.model.CommandResponse
import com.ola.companion.data.model.FeatureCommandRequest
import com.ola.companion.data.model.ScooterInfo
import com.ola.companion.data.model.OrdersInfoResponse
import com.ola.companion.data.model.ScooterStatus
import com.ola.companion.data.model.VehicleAuthRequest
import com.ola.companion.data.model.VehicleAuthResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
import retrofit2.http.Tag

/**
 * Data API contract. Base URL comes from the configured backend; the auth host is
 * separate, see [AuthApi].
 */
interface OlaApi {

    @POST("thor-stc/v2/consumer/2w/auth")
    suspend fun exchangeVehicleToken(
        @Body body: VehicleAuthRequest,
        @Query("anonymousUser") anonymousUser: Boolean = false,
    ): Response<ApiEnvelope<VehicleAuthResponse>>

    // --- Vehicle state (tq/e.java) ---

    @GET("api/config/v2/poll/vehicle/statistics")
    suspend fun scooterStatus(@Tag session: VehicleSession): Response<ApiEnvelope<ScooterStatus>>

    @GET("thor/v1/vehicle/info")
    suspend fun scooterInfo(@Tag session: VehicleSession): Response<ApiEnvelope<ScooterInfo>>

    @GET("/v1/vehicles/location")
    suspend fun vehicleLocation(@Query("uda_uuid") udaUuid: String): Response<ApiEnvelope<com.ola.companion.data.model.ScooterLocation>>

    /**
     * Lock / unlock / open-trunk. Returns the raw body: the original decides
     * success purely from the HTTP status, and a strict model could turn an
     * accepted command into a reported failure if the server's shape differs.
     */
    @POST("/v1/commander/issuecommand")
    suspend fun issueCommand(
        @Body body: com.ola.companion.data.model.IssueCommandRequest,
        @Tag session: VehicleSession,
    ): Response<okhttp3.ResponseBody>

    /** Find-my-scooter (blink / horn) and deactivate-alarm. */
    @POST("v1/users/actions")
    suspend fun vehicleAction(
        @Body body: com.ola.companion.data.model.VehicleActionRequest,
        @Tag session: VehicleSession,
    ): Response<okhttp3.ResponseBody>

    /** Settings toggle endpoint (Smart Park / Brake-by-wire / Vacation). NOT lock. */
    @POST("/v1/vehicle/feature/command")
    suspend fun sendFeatureCommand(@Body body: FeatureCommandRequest, @Tag session: VehicleSession): Response<ApiEnvelope<CommandResponse>>

    // --- Ride-mode restriction (RIDE_RESTRICTIONS / MODE): the only scooter-side
    // "mode lock" the original app has. Blocks Sport and/or Hyper; cannot pin a mode.
    @GET("thor-stc/v1/users/profiles/channel/settings/RIDE_RESTRICTIONS")
    suspend fun rideRestrictions(
        @retrofit2.http.Header("X-SECONDARY-UDA-UUID") profileUuid: String,
        @Tag session: VehicleSession,
    ): Response<com.ola.companion.data.model.RideRestrictionsResponse>

    @POST("thor-stc/v1/users/profiles/channel/settings/")
    suspend fun createModeRestriction(
        @Body body: com.ola.companion.data.model.CreateModeRestrictionRequest,
        @Tag session: VehicleSession,
    ): Response<com.ola.companion.data.model.ModeRestrictionWriteResponse>

    @PUT("thor-stc/v1/users/profiles/channel/settings/RIDE_RESTRICTIONS/items/MODE")
    suspend fun updateModeRestriction(
        @Body body: com.ola.companion.data.model.UpdateModeRestrictionRequest,
        @Tag session: VehicleSession,
    ): Response<com.ola.companion.data.model.ModeRestrictionWriteResponse>

    @PUT("/thor/v1/vehicle/name")
    suspend fun renameVehicle(@Body body: Map<String, String>): Response<ApiEnvelope<CommandResponse>>

    @POST("/api/v1/vehicleStatistics/regen/{vin}")
    suspend fun regenStats(@retrofit2.http.Path("vin") vin: String): Response<Unit>

    // --- Ride stats (tq/e.java) ---

    @POST("v1/ride-stats/history/search")
    suspend fun rideHistory(@Body body: RideHistorySearchRequest): Response<RideHistoryResponse>

    @POST("v1/ride-stats/search")
    suspend fun allTimeRideStats(
        @Body body: RideHistorySearchRequest,
        @Tag session: VehicleSession,
    ): Response<ApiEnvelope<AllTimeRideStats>>

    @GET("v1/ride-stats/achievements")
    suspend fun achievements(): Response<ApiEnvelope<List<Achievement>>>

    @GET("thor-stc/v1/ride-stats/daily-aggregation")
    suspend fun dailyAggregation(
        @Query("startTime") startTime: String,
        @Query("scooterVariant") scooterVariant: String,
    ): Response<ApiEnvelope<DailyRideDetail>>

    @GET("thor-stc/v1/users/vehicles/batteryConsumptionStatistics")
    suspend fun batteryConsumptionStats(@Tag session: VehicleSession): Response<ApiEnvelope<BatteryConsumptionStats>>

    // --- Vehicle discovery: source of the UDA UUID (tq/e.java S0) ---

    @GET("v2/users/orders/info")
    suspend fun ordersInfo(@Tag account: VehicleSession): Response<OrdersInfoResponse>

    /**
     * Server logout. Untagged and token-carrying so it can run during sign-out
     * after the local session has already been cleared.
     */
    @PUT("thor/v1/consumer/2w/logout")
    suspend fun logout(
        @retrofit2.http.Header("X-ACCESS-TOKEN") accessToken: String,
        @retrofit2.http.Header("X-UDA-UUID") udaUuid: String?,
    ): Response<okhttp3.ResponseBody>

    // --- Generic authenticated GET for the endpoint explorer (read-only). ---

    @GET
    suspend fun rawGet(@retrofit2.http.Url url: String): Response<okhttp3.ResponseBody>

    @POST
    suspend fun rawPost(
        @retrofit2.http.Url url: String,
        @Body body: com.google.gson.JsonElement,
        @Tag session: VehicleSession,
    ): Response<okhttp3.ResponseBody>

}
