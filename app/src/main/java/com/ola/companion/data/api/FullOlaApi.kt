package com.ola.companion.data.api

import com.google.gson.JsonElement
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

/**
 * Complete typed surface of Ola Companion 5.4.1 KongService + login/refresh APIs.
 * Every recovered endpoint is present; untyped responses use JsonElement so the
 * whole contract is callable. Base host is kong2 unless the path implies otherwise.
 */
interface FullOlaApi {

    @GET("/v1/oauth2/channel/token")
    suspend fun getOauth2ChannelToken(@Header("Authorization") hAuthorization: String?): Response<JsonElement>

    @GET("/v1/vehicles/location")
    suspend fun getVehiclesLocation(@Query("uda_uuid") qudauuid: String?): Response<JsonElement>

    @POST("/v1/users/locations/recently-searched-locations")
    suspend fun postLocationsRecentlySearchedLocations(@Header("X-Client-Id") hXClientId: String?, @Header("Authorization") hAuthorization: String?, @Body body: JsonElement): Response<JsonElement>

    @GET("thor-stc/v1/ride-stats/daily-aggregation")
    suspend fun getRideStatsDailyAggregation(@Query("startTime") qstartTime: String?, @Query("scooterVariant") qscooterVariant: String?): Response<JsonElement>

    @GET("/v1/profiles")
    suspend fun getProfiles(): Response<JsonElement>

    @GET("v1/feature-pack/categories")
    suspend fun getFeaturePackCategories(): Response<JsonElement>

    @POST("/blaze/v1/action/createTicket")
    suspend fun postBlazeActionCreateticket(@Header("X-Tenant") hXTenant: String?, @Header("accept") haccept: String?, @Body body: JsonElement): Response<JsonElement>

    @POST("v1/ride-stats/history/search")
    suspend fun postRideStatsHistorySearch(@Body body: JsonElement): Response<JsonElement>

    @GET("thor-stc/v1/users/onboarding-by-order-id")
    suspend fun getOnboardingByOrderId(@Header("order-id") horderid: String?, @Header("X-User-Theme") hXUserTheme: String?): Response<JsonElement>

    @PUT("/thor/v2/consumer/2w/device/register")
    suspend fun putDeviceRegister(@Body body: JsonElement): Response<JsonElement>

    @GET("thor/api/config/v1/configurations")
    suspend fun getConfigConfigurations(@Header("config_type") hconfigtype: String?, @Header("client") hclient: String?): Response<JsonElement>

    @GET("v1/ride-stats/details")
    suspend fun getRideStatsDetails(@Query("start_time") qstarttime: String?): Response<JsonElement>

    @PUT("/v1/custom-drive-mode")
    suspend fun putCustomDriveMode(@Body body: JsonElement): Response<JsonElement>

    @PUT("v1/service-mode/rating")
    suspend fun putServiceModeRating(@Body body: JsonElement): Response<JsonElement>

    @PUT("/v1/road-trip-mode/trips")
    suspend fun putRoadTripModeTrips(@Header("feature_token") hfeaturetoken: String?, @Body body: JsonElement): Response<JsonElement>

    @GET("thor/api/config/v1/forceUpdate")
    suspend fun getConfigForceupdate(@Header("client") hclient: String?): Response<JsonElement>

    @POST("/v1/ev/users/otp/verify")
    suspend fun postEvUsersOtpVerify(@Header("verification_id") hverificationid: String?, @Body body: JsonElement): Response<JsonElement>

    @GET("v1/users/2w/emergency/sos/")
    suspend fun getUsersEmergencySos(): Response<JsonElement>

    @POST("/v2/avatar/profiles")
    suspend fun postAvatarProfiles(@Body body: JsonElement): Response<JsonElement>

    @POST("thor-stc/v2/consumer/2w/auth")
    suspend fun postAuth(@Query("anonymousUser") qanonymousUser: String?, @Body body: JsonElement): Response<JsonElement>

    @GET("api/oms/v1/referral/ranking/getUserReferrerDetails")
    suspend fun getOmsReferralRankingGetuserreferrerdetails(@Header("X-OEM-TOKEN-tenant_id") hXOEMTOKENtenantid: String?): Response<JsonElement>

    @GET("api/config/v2/poll/vehicle/statistics")
    suspend fun getConfigPollVehicleStatistics(): Response<JsonElement>

    @GET("thor-stc/api/config/v1/feature/preferences")
    suspend fun getConfigFeaturePreferences(): Response<JsonElement>

    @POST("api/oms/v1/referral/ranking/send/reminder")
    suspend fun postReferralRankingSendReminder(@Query("id") qid: String?): Response<JsonElement>

    @POST("/thor-stc/hyper-chargers/users/feedback")
    suspend fun postHyperChargersUsersFeedback(@Body body: JsonElement): Response<JsonElement>

    @POST("api/oms/v2/orders/referrals")
    suspend fun postOmsOrdersReferrals(@Body body: JsonElement): Response<JsonElement>

    @GET("/thor-stc/api/config/v5/home")
    suspend fun getConfigHome(@Header("X-Model-Name") hXModelName: String?, @Header("X-Model-Manufacturer") hXModelManufacturer: String?, @Header("X-Model-Version") hXModelVersion: String?, @Header("X-Model-Battery") hXModelBattery: String?): Response<JsonElement>

    @PATCH("thor-stc/v1/users/profiles/channel/settings/{settingsId}/items/{type}")
    suspend fun patchSettingsSettingsidItemsType(@Path("settingsId") settingsId: String, @Path("type") type: String, @Body body: JsonElement): Response<JsonElement>

    @GET("thor-stc/v1/users/onboarding-by-user-id")
    suspend fun getOnboardingByUserId(): Response<JsonElement>

    @GET("/v1/custom-drive-mode")
    suspend fun getCustomDriveMode(): Response<JsonElement>

    @GET("thor-stc/v1/add-ons/OLA_CARE/products/{productType}/policy-details'")
    suspend fun getProductsProducttypePolicyDetails(@Path("productType") productType: String): Response<JsonElement>

    @POST("/v1/vehicle/features/sync-status")
    suspend fun postVehicleFeaturesSyncStatus(@Body body: JsonElement): Response<JsonElement>

    @PUT("thor/v1/profile/validate/pin")
    suspend fun putProfileValidatePin(@Body body: JsonElement): Response<JsonElement>

    @GET("v2/users/orders/info")
    suspend fun getUsersOrdersInfo(): Response<JsonElement>

    @GET("api/oms/v1/referral/ranking/getTop3ReferralRankings")
    suspend fun getOmsReferralRankingGettop3referralrankings(@Header("X-OEM-TOKEN-tenant_id") hXOEMTOKENtenantid: String?): Response<JsonElement>

    @POST("/v1/api/debug")
    suspend fun postDebug(@Body body: JsonElement): Response<JsonElement>

    @GET("thor/v1/value/addon/product/getDetails")
    suspend fun getValueAddonProductGetdetails(@Query("vin") qvin: String?, @Query("source") qsource: String?, @Query("provide-pricing") qprovidepricing: String?): Response<JsonElement>

    @PUT("thor/v1/consumer/2w/communications")
    suspend fun putCommunications(@Header("X-OEM-TOKEN-tenant_id") hXOEMTOKENtenantid: String?, @Header("X-OEM-TOKEN-email") hXOEMTOKENemail: String?, @Body body: JsonElement): Response<JsonElement>

    @POST("/v1/ev/users/otp/generate")
    suspend fun postEvUsersOtpGenerate(@Body body: JsonElement): Response<JsonElement>

    @PUT("thor-stc/v1/users/profiles/channel/settings/{RIDE_RESTRICTIONS}/items/{itemId}")
    suspend fun putRideRestrictionsItemsItemid(@Path("RIDE_RESTRICTIONS") RIDERESTRICTIONS: String, @Path("itemId") itemId: String, @Body body: JsonElement): Response<JsonElement>

    @GET("/v1/road-trip-mode/trips/{trip-uuid}")
    suspend fun getModeTripsTripUuid(@Header("feature_token") hfeaturetoken: String?): Response<JsonElement>

    @GET("/v1/users/locations/recently-searched-locations")
    suspend fun getLocationsRecentlySearchedLocations(@Header("X-Client-Id") hXClientId: String?, @Header("Authorization") hAuthorization: String?): Response<JsonElement>

    @GET("/v1/users/profiles/channel/profile-specific-actions/{VEHICLE_ACCESS_TRANSFER}/requests/{requestUUID}/status")
    suspend fun getTransferRequestsRequestuuidStatus(@Path("VEHICLE_ACCESS_TRANSFER") VEHICLEACCESSTRANSFER: String, @Path("requestUUID") requestUUID: String): Response<JsonElement>

    @POST("thor-stc/v1/users/profiles/channel/settings/")
    suspend fun postUsersProfilesChannelSettings(@Body body: JsonElement): Response<JsonElement>

    @PATCH("/v1/custom-drive-mode/adaptive-boost")
    suspend fun patchDriveModeAdaptiveBoost(@Body body: JsonElement): Response<JsonElement>

    @POST("thor/v1/bootstrap/getlocale")
    suspend fun postBootstrapGetlocale(): Response<JsonElement>

    @GET("thor-stc/v1/users/vehicles/batteryConsumptionStatistics/timeBased")
    suspend fun getUsersVehiclesBatteryconsumptionstatisticsTimebased(): Response<JsonElement>

    @GET("thor-stc/v2/add-ons/Content/info")
    suspend fun getAddOnsContentInfo(): Response<JsonElement>

    @PUT("thor/api/config/v1/feature/preferences")
    suspend fun putConfigFeaturePreferences(@Body body: JsonElement): Response<JsonElement>

    @GET("thor-stc/v1/users/profiles/channel/settings/SETTINGS")
    suspend fun getProfilesChannelSettingsSettings(@Header("X-SECONDARY-UDA-UUID") hXSECONDARYUDAUUID: String?, @Header("uda_uuid") hudauuid: String?): Response<JsonElement>

    @GET("api/contact/v1/city-codes")
    suspend fun getContactCityCodes(): Response<JsonElement>

    @POST("/thor/soteria/otp/verify")
    suspend fun postSoteriaOtpVerify(@Body body: JsonElement): Response<JsonElement>

    @GET("thor-stc/v1/users/secondary-users/profiles/channel/settings/SAFETY_AND_SECURITY_SETTINGS")
    suspend fun getSafetyAndSecuritySettings(): Response<JsonElement>

    @PUT("/thor/v1/vehicle/name")
    suspend fun putVehicleName(@Body body: JsonElement): Response<JsonElement>

    @GET("/api/oms/v1/orders/credits/balance")
    suspend fun getOmsOrdersCreditsBalance(): Response<JsonElement>

    @GET("v1/ride-stats/achievements")
    suspend fun getRideStatsAchievements(): Response<JsonElement>

    @GET("v1/add-ons/feature-pack/transaction/details")
    suspend fun getFeaturePackTransactionDetails(@Query("vin") qvin: String?, @Query("source") qsource: String?, @Query("provide-transaction") qprovidetransaction: String?): Response<JsonElement>

    @POST("/roadside-assist/api/ev-charging/pricing/get-pricing-configs")
    suspend fun postPricingGetPricingConfigs(@Body body: JsonElement): Response<JsonElement>

    @PUT("thor/v1/profile/pin")
    suspend fun putProfilePin(@Body body: JsonElement): Response<JsonElement>

    @POST("/v1/profiles/resend-invite")
    suspend fun postProfilesResendInvite(@Header("SEC_UDA_UUID") hSECUDAUUID: String?): Response<JsonElement>

    @GET("/v1/avatar/data/checkstatus/{uuid}")
    suspend fun getAvatarDataCheckstatusUuid(@Path("uuid") uuid: String, @Query("last_attempt") qlastattempt: String?): Response<JsonElement>

    @GET("thor/api/config/v1/settings/notificationcentre")
    suspend fun getConfigSettingsNotificationcentre(): Response<JsonElement>

    @PUT("v1/users/2w/emergency/sos/")
    suspend fun putUsersEmergencySos(@Query("sos_enabled") qsosenabled: String?): Response<JsonElement>

    @POST("v1/users/generic/capp")
    suspend fun postUsersGenericCapp(@Body body: JsonElement): Response<JsonElement>

    @PATCH("thor-stc/v1/users/profiles/channel/settings/{RIDE_RESTRICTIONS}/items/{itemId}")
    suspend fun patchRideRestrictionsItemsItemid(@Path("RIDE_RESTRICTIONS") RIDERESTRICTIONS: String, @Path("itemId") itemId: String, @Body body: JsonElement): Response<JsonElement>

    @PUT("/v1/road-trip-mode/groups/invite/accept")
    suspend fun putModeGroupsInviteAccept(@Body body: JsonElement): Response<JsonElement>

    @POST("v1/ride-stats/search")
    suspend fun postRideStatsSearch(@Body body: JsonElement): Response<JsonElement>

    @GET("/v1/road-trip-mode/groups/invite")
    suspend fun getTripModeGroupsInvite(@Query("group_uuid") qgroupuuid: String?): Response<JsonElement>

    @GET("/blaze/v1/article/id/{article_id}")
    suspend fun getArticleIdArticleId(@Path("article_id") articleid: String, @Query("index_type") qindextype: String?, @Query("index_name") qindexname: String?): Response<JsonElement>

    @POST("/thor/soteria/otp/generate")
    suspend fun postSoteriaOtpGenerate(@Body body: JsonElement): Response<JsonElement>

    @PUT("/v1/road-trip-mode/groups/users")
    suspend fun putTripModeGroupsUsers(@Header("feature_token") hfeaturetoken: String?, @Body body: JsonElement): Response<JsonElement>

    @PUT("/thor/v1/profile/settings/{uuid}")
    suspend fun putProfileSettingsUuid(@Path("uuid") uuid: String, @Body body: JsonElement): Response<JsonElement>

    @PUT("/v1/road-trip-mode/groups")
    suspend fun putRoadTripModeGroups(@Header("feature_token") hfeaturetoken: String?, @Body body: JsonElement): Response<JsonElement>

    @POST("/v1/commander/issuecommand")
    suspend fun postCommanderIssuecommand(@Body body: JsonElement): Response<JsonElement>

    @PATCH("/v1/custom-drive-mode/toggle-settings")
    suspend fun patchDriveModeToggleSettings(@Body body: JsonElement): Response<JsonElement>

    @GET("/v3/driver/docs/get")
    suspend fun getDriverDocsGet(@Header("accept") haccept: String?): Response<JsonElement>

    @GET("v1/users/2w/emergency/contacts/")
    suspend fun getUsersEmergencyContacts(): Response<JsonElement>

    @PUT("/thor/v1/profile/force/pin")
    suspend fun putProfileForcePin(@Body body: JsonElement): Response<JsonElement>

    @POST("/v1/locations")
    suspend fun postLocations(@Query("uda_uuid") qudauuid: String?, @Body body: JsonElement): Response<JsonElement>

    @GET("thor-stc/v1/add-ons/OLA_CARE/info")
    suspend fun getOnsOlaCareInfo(@Query("benefits") qbenefits: String?): Response<JsonElement>

    @POST("v1/users/feeds")
    suspend fun postUsersFeeds(@Body body: JsonElement): Response<JsonElement>

    @POST("/v1/vehicle/feature/command")
    suspend fun postVehicleFeatureCommand(@Body body: JsonElement): Response<JsonElement>

    @GET("thor-stc/v1/users/vehicles/batteryConsumptionStatistics")
    suspend fun getUsersVehiclesBatteryconsumptionstatistics(): Response<JsonElement>

    @GET("/v1/road-trip-mode/groups/{group_uuid}")
    suspend fun getModeGroupsGroupUuid(@Path("group_uuid") groupuuid: String, @Header("feature_token") hfeaturetoken: String?): Response<JsonElement>

    @POST("/api/v1/vehicleStatistics/regen/{vin}")
    suspend fun postVehiclestatisticsRegenVin(@Path("vin") vin: String, @Body body: JsonElement): Response<JsonElement>

    @GET("/v1/locations")
    suspend fun getLocations(@Query("uda_uuid") qudauuid: String?, @Query("since") qsince: String?, @Query("till") qtill: String?): Response<JsonElement>

    @GET("v1/location-sharing/link")
    suspend fun getLocationSharingLink(@Query("sharing_time_min") qsharingtimemin: String?): Response<JsonElement>

    @GET("thor-stc/v1/users/profiles/channel/settings/MAPS_SETTINGS_ENABLE")
    suspend fun getSettingsMapsSettingsEnable(@Header("X-SECONDARY-UDA-UUID") hXSECONDARYUDAUUID: String?): Response<JsonElement>

    @GET("/v1/road-trip-mode/groups/invite/details")
    suspend fun getModeGroupsInviteDetails(@Query("invite_uuid") qinviteuuid: String?): Response<JsonElement>

    @POST("thor-stc/v1/users/profiles/phone-num-change-verification")
    suspend fun postPhoneNumChangeVerification(@Body body: JsonElement): Response<JsonElement>

    @GET("/v1/users/profiles/channel/profile-specific-actions/{RESET_PASSCODE}/requests/{requestUUID}/status")
    suspend fun getPasscodeRequestsRequestuuidStatus(@Path("RESET_PASSCODE") RESETPASSCODE: String, @Path("requestUUID") requestUUID: String): Response<JsonElement>

    @GET("v2/add-ons/{productType}/products")
    suspend fun getAddOnsProducttypeProducts(@Path("productType") productType: String): Response<JsonElement>

    @GET("api/config/v6/configurations")
    suspend fun getConfigConfigurations2(@Header("config_type") hconfigtype: String?, @Header("client") hclient: String?): Response<JsonElement>

    @POST("thor/v1/strength")
    suspend fun postStrength(@Body body: JsonElement): Response<JsonElement>

    @POST("/voltron/api/v1/hyper-chargers/search/")
    suspend fun postVoltronHyperChargersSearch(@Body body: JsonElement): Response<JsonElement>

    @GET("thor-stc/v1/users/profiles/channel/settings/{settingsId}")
    suspend fun getProfilesChannelSettingsSettingsid(@Path("settingsId") settingsId: String, @Header("X-SECONDARY-UDA-UUID") hXSECONDARYUDAUUID: String?): Response<JsonElement>

    @POST("v1/users/actions")
    suspend fun postUsersActions(@Body body: JsonElement): Response<JsonElement>

    @POST("thor-stc/v1/ride-stats/energy-insights/search")
    suspend fun postStatsEnergyInsightsSearch(@Body body: JsonElement): Response<JsonElement>

    @GET("/v1/users/orders/validity")
    suspend fun getUsersOrdersValidity(@Query("lastSixDigits") qlastSixDigits: String?): Response<JsonElement>

    @GET("thor-stc/v1/users/profiles/channel/settings/RIDE_RESTRICTIONS")
    suspend fun getChannelSettingsRideRestrictions(@Header("X-SECONDARY-UDA-UUID") hXSECONDARYUDAUUID: String?): Response<JsonElement>

    @POST("/v1/users/profiles/channel/profile-specific-actions/")
    suspend fun postChannelProfileSpecificActions(@Header("verification_id") hverificationid: String?, @Body body: JsonElement): Response<JsonElement>

    @POST("thor-stc/v1/users/initiate-profile-change")
    suspend fun postUsersInitiateProfileChange(@Body body: JsonElement): Response<JsonElement>

    @GET("thor/v1/consumer/2w/user")
    suspend fun getUser(@Header("X-OEM-TOKEN-tenant_id") hXOEMTOKENtenantid: String?, @Query("response_type") qresponsetype: String?): Response<JsonElement>

    @GET("/v1/road-trip-mode/groups/trips/details")
    suspend fun getModeGroupsTripsDetails(@Header("feature_token") hfeaturetoken: String?): Response<JsonElement>

    @GET("thor/v1/vehicle/info")
    suspend fun getVehicleInfo(): Response<JsonElement>

    @GET("thor-stc/v1/users/secondary-users/profiles/channel/settings/RIDE_RESTRICTIONS")
    suspend fun getChannelSettingsRideRestrictions2(): Response<JsonElement>

    @GET("thor-stc/v2/add-ons/items")
    suspend fun getAddOnsItems(): Response<JsonElement>

    @GET("thor-stc/api/config/v3/configurations")
    suspend fun getConfigConfigurations3(@Header("config_type") hconfigtype: String?, @Header("accept") haccept: String?, @Header("client") hclient: String?): Response<JsonElement>

    @PUT("thor/v1/consumer/2w/logout")
    suspend fun putLogout(): Response<JsonElement>

    @POST("v1/users/2w/emergency/contacts/")
    suspend fun postUsersEmergencyContacts(@Body body: JsonElement): Response<JsonElement>

    @POST("thor/v1/profile/pin")
    suspend fun postProfilePin(@Body body: JsonElement): Response<JsonElement>

    @POST("/thor/v1/value/addon/product/free-trial-update")
    suspend fun postProductFreeTrialUpdate(@Body body: JsonElement): Response<JsonElement>

    @GET("/v1/users/bess/info")
    suspend fun getUsersBessInfo(): Response<JsonElement>

    @GET("/api/config/v1/poll/bess/statistics")
    suspend fun getConfigPollBessStatistics(): Response<JsonElement>

    @GET("v2/users/onboarding-by-profile-id")
    suspend fun getOnboardingByProfileId(@Header("X-UDA-UUID") hXUDAUUID: String?): Response<JsonElement>

    @POST("/maps-trip-feedback")
    suspend fun postMapsTripFeedback(@Body body: JsonElement): Response<JsonElement>

    @POST("/fullkyc/insurance-service/insurance/motor/ev-renewal/lead")
    suspend fun postMotorEvRenewalLead(@Body body: JsonElement): Response<JsonElement>

    @GET("/places/v1/maps/api/place/autocomplete/json")
    suspend fun getMapsPlaceAutocompleteJson(@Query("input") qinput: String?, @Query("location") qlocation: String?): Response<JsonElement>

    @GET("/api/v1/favourites")
    suspend fun getFavourites(): Response<JsonElement>

    @GET("places/v1/maps/api/place/get_by_layers/json/")
    suspend fun getGetByLayersJson(@Query("location") qlocation: String?, @Query("radius") qradius: String?, @Query("layers") qlayers: String?, @Query("strictbounds") qstrictbounds: String?, @Query("addendum") qaddendum: String?, @Query("limit") qlimit: String?, @Query("page") qpage: String?): Response<JsonElement>

    @POST("/api/v1/favourites")
    suspend fun postFavourites(@Body body: JsonElement): Response<JsonElement>

    @GET("/places/v1/maps/api/geocode/json")
    suspend fun getPlacesMapsGeocodeJson(@Query("latlng") qlatlng: String?): Response<JsonElement>

    @GET("/places/v1/maps/api/place/details/json")
    suspend fun getMapsPlaceDetailsJson(@Query("place_id") qplaceid: String?): Response<JsonElement>

    @PUT("/api/v1/favourites")
    suspend fun putFavourites(@Header("X-Fav-Id") hXFavId: String?, @Body body: JsonElement): Response<JsonElement>

    @POST("/v1/locations/directions")
    suspend fun postLocationsDirections(@Header("X-Client-Id") hXClientId: String?, @Query("origin") qorigin: String?, @Query("destination") qdestination: String?, @Query("key") qkey: String?, @Query("alternatives") qalternatives: String?, @Query("overview") qoverview: String?, @Query("steps") qsteps: String?, @Query("mode") qmode: String?, @Query("traffic_metadata") qtrafficmetadata: String?, @Query("step_geo") qstepgeo: String?, @Query("leg_geo") qleggeo: String?, @Query("waypoints") qwaypoints: String?): Response<JsonElement>

    @POST("thor/v1/consumer/2w/token/refresh")
    suspend fun postTokenRefresh(@Header("X-REFRESH-TOKEN") hXREFRESHTOKEN: String?): Response<JsonElement>

    @POST("v4/user/confirm_login")
    suspend fun postUserConfirmLogin(@Body body: JsonElement): Response<JsonElement>

    @POST("v4/user/initiate_login_signup")
    suspend fun postUserInitiateLoginSignup(@Body body: JsonElement): Response<JsonElement>

    @POST("v1/tokens/initialize")
    suspend fun postTokensInitialize(@Body body: JsonElement): Response<JsonElement>

    @POST("v4/user/resetPassword")
    suspend fun postUserResetpassword(@Body body: JsonElement): Response<JsonElement>

    @POST("v4/user/create_user_account")
    suspend fun postUserCreateUserAccount(@Body body: JsonElement): Response<JsonElement>

    @POST("v4/user/trigger_ivr")
    suspend fun postUserTriggerIvr(@Body body: JsonElement): Response<JsonElement>

    @GET("v3/config/new")
    suspend fun getConfigNew(): Response<JsonElement>

    @GET("v4/user/get_ivr_status")
    suspend fun getUserGetIvrStatus(): Response<JsonElement>

    @POST("v4/user/verify_login_signup_otp")
    suspend fun postVerifyLoginSignupOtp(@Body body: JsonElement): Response<JsonElement>

    @POST("v3/user/login")
    suspend fun postUserLogin(@Body body: JsonElement): Response<JsonElement>

    @POST("v4/user/reactivate_account")
    suspend fun postUserReactivateAccount(@Body body: JsonElement): Response<JsonElement>

    @GET("v3/user/call_user")
    suspend fun getUserCallUser(): Response<JsonElement>

}