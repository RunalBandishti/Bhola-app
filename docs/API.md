# Ola Electric Companion 5.4.1 — recovered HTTP contract

Source: `com.olaelectric.companion` v5.4.1 (versionCode 1344), base.apk decompiled with JADX 1.5.6.
All traffic targets `https://kong2.olaelectric.com/`. Endpoints below are Retrofit annotations from
`tq/e.java` (KongService), `kj/a.java` (LoginApi), `tq/h.java` (RefreshService) and `kj/a.java`.

## Confirmed from a live iOS capture (2026-12-06)

A mitmproxy capture of Companion **5.7.0 on iOS** produced real 200s. This is the
authoritative contract; earlier static-only guesses were wrong in three places.

### Login SDK headers (apps2.olacabs.com)

Required, and the reason bare requests get `401 "Invalid headers"`:

```
content-type: application/json
x-session-id: <UUID, also sent as ?unique_id>
app_version:  5.7.0
x-os:         iOS_27.2.1          (android equivalent: ANDROID_<release>)
api-key:      <present>
priority:     u=3, i
x-trace-id:   <epoch millis>
x-request-id: <random base64>
user-agent:   olaconsumerapp/5.7.0 (iOS/27.2.1)
device_id:    <UUID>
install_id:   <UUID>
client:       iphone
```

### Confirmed flow

1. `POST apps2/v1/tokens/initialize?unique_id&tenant=ola-login-sdk&device_id&login_source=ola_electric&install_id`
   body `{"adfv":"<device uuid>"}`
   → `{"status":"SUCCESS","session_tokens":{"access_token":"...","auth_configs":[...]}}`

2. `PUT kong2/thor/v2/consumer/2w/device/register` (empty body) → `202`

3. `POST apps2/v4/user/initiate_login_signup?login_source=ola_electric&tenant=ola-login-sdk`
   body `{tenant, gamification_enabled, mobile, country_code, adfv, login_source, install_id, device_model, device_id}`
   → `{verification_id, next_screen:"otp", timer, is_new_user, ...}`

4. `POST apps2/v4/user/verify_login_signup_otp?tenant=ola-login-sdk&login_source=ola_electric`
   body `{device_model, install_id, code, tenant, login_source, mobile, verification_id, country_code, device_id, adfv}`
   → `{session:{id, user_id, refresh_token, expiry_time, ...}}`

5. `POST kong2/thor-stc/v2/consumer/2w/auth`
   body `{"ola_refresh_token":"<session.refresh_token>","ola_auth_token":"<session.id>"}`
   → `{data:{tenant:"TWO_WHEELER", oem_auth_token, oem_refresh_token, oem_user_created, utm_uuid, app_mode}}`

**`oem_auth_token` is the `X-ACCESS-TOKEN`.** It is a JWT; its payload carries
`user_type`, `app_mode`, `tenant_id`, `tenant_type`, `entity_type`, `device_id`,
`token_type`, `expire_at`. There is **no `uda_uuid`** in the response — the earlier
guess about `X-UDA-UUID` on first login was wrong.

### Vehicle discovery and the UDA UUID

Vehicle endpoints (`thor/v1/vehicle/info`, `api/config/v2/poll/vehicle/statistics`)
require an `X-UDA-UUID` header identifying the paired scooter. Missing it returns:

```
400 {"status":"Missing request header 'X-UDA-UUID' ...","title":"Unable to connect"}
```

The UDA UUID comes from `GET v2/users/orders/info`:

```
data.two_wheeler[] -> { uda_uuid, vin, scooter_name, vehicle_variant,
                        registration_number, battery_soc, range, order_status }
```

An account with no vehicle returns `two_wheeler: []` and `app_state: DISCOVERY`
(from `thor/v1/consumer/2w/user`). On such an account the official app shows the
same buy-a-scooter state; there is no vehicle data to fetch.

Verified live 2026-12-06 with a captured OEM token (COMPANION / TWO_WHEELER,
~182 days to expiry): `orders/info` and `consumer/2w/user` returned 200;
vehicle calls returned the `X-UDA-UUID` 400 because the account has zero vehicles.

### Data API headers (kong2.olaelectric.com)

```
content-type: application/json
x-device-app: COMPANION_APP
priority:     u=3, i
locale:       en
config_locale: en
x-request-id: <UUID>
user-agent:   IOS
x-device-id:  <same UUID as the device_id above>
x-app-version: v5.7.0
client:       APP
```

Note `client: APP` on data calls versus `client: iphone` on auth calls — they are
different values, and `x-device-id` must match the `device_id` used at login.

## Base URLs — there are three, not one

The shipped app builds separate Retrofit instances per host. Getting this wrong meant
every auth call 404'd against Kong.

| Host | Serves | Evidence |
|---|---|---|
| `https://kong2.olaelectric.com/` | vehicle state, ride stats, profiles | `ak/r.java` |
| `https://apps2.olacabs.com/` | **auth**: OTP, login, session, refresh | `OlaLoginManager.java:114` |
| `https://maps.olaelectric.com/` | places search, HyperChargers | `maps.olaelectric.com` returns 401; Kong 404s |

Verified live 2026-12-06 with dummy data:

```
GET  kong2/thor/v1/vehicle/info                     -> 401 "Kong Error : X-ACCESS-TOKEN not given."
POST kong2/v1/ride-stats/history/search             -> 401 "Kong Error : X-ACCESS-TOKEN not given."
POST apps2/v3/user/call_user                        -> 400 {"message":"error"}
POST kong2/v3/user/call_user                        -> 404 no Route matched
GET  maps/places/v1/maps/api/place/get_by_layers/   -> 401 Unauthorized
```

The Kong 401s name the exact missing header, confirming those routes exist and need
only `X-ACCESS-TOKEN`. The apps2 400 on `call_user` is still unexplained: it returns
the same body for empty, valid-shaped and malformed mobile numbers, so a required
field is missing upstream of mobile validation.

## Common headers (KongInterceptor, `sq/e.java`)

| Header | Value |
|---|---|
| `X-Device-ID` | `Settings.Secure.ANDROID_ID` |
| `X-Request-ID` | random UUID v4 per request |
| `X-APP-VERSION` | `v5.4.1` |
| `X-Device-APP` | `COMPANION_APP` |
| `locale` / `config_locale` | `en` |
| `country_code` | `IN` |
| `User-Agent` | `ANDROID` |
| `X-UDA-UUID` | scooter UDA uuid (when paired) |
| `X-ACCESS-TOKEN` | OEM auth token (when logged in) |

## Auth flow

1. `POST v1/tokens/initialize` — returns `AuthSessionResponse` (auth session tokens).
2. `POST v4/user/initiate_login_signup` (also `v3/user/call_user` for OTP) with `dialing_code`, `mobile`, `device_model`, `ssid`, `rooted`, `country_code`.
3. `POST v4/user/verify_login_signup_otp` — `OTP` + session.
4. `POST v4/user/confirm_login` / `v3/user/login` → `LoginResponse.auth_key` + `session`.
5. `POST thor-stc/v2/consumer/2w/auth` — exchanges the consumer token for the OEM token used as `X-ACCESS-TOKEN`.
6. Refresh: `POST thor/v1/consumer/2w/token/refresh` with header `X-REFRESH-TOKEN`.

## Endpoints

| Method | Path | Headers | Query | Body | Response |
|---|---|---|---|---|---|
| GET | `/api/config/v1/poll/bess/statistics` |  |  |  | bess.BatteryStatisticsPollResponseData |
| GET | `/api/oms/v1/orders/credits/balance` |  |  |  | companion.ReferEarnCreditsResponse |
| GET | `/api/v1/favourites` |  |  |  | java.util.List<favourite.FavouriteResponseData |
| POST | `/api/v1/favourites` |  |  | data.dataModels.favourite.CreateFavouriteRequestData | favourite.FavouriteResponseData |
| PUT | `/api/v1/favourites` | X-Fav-Id |  | data.dataModels.favourite.UpdateFavouriteRequestData | my.x<java.lang.Void |
| POST | `/api/v1/vehicleStatistics/regen/{vin}` |  |  | domain.domainModels.scooterSettings.S1XSettingsLTERequestEntity | org.json.JSONObject |
| POST | `/blaze/v1/action/createTicket` | X-Tenant, accept |  | data.dataModels.map.hypercharger.IssueBody | map.hypercharger.CreateTicketResponse |
| GET | `/blaze/v1/article/id/{article_id}` |  | index_type, index_name |  | java.util.List<map.hypercharger.HyperChargerIssue |
| POST | `/fullkyc/insurance-service/insurance/motor/ev-renewal/lead` |  |  | data.dataModels.addons.InsuranceBodyData | addons.InsuranceDetailResponseData |
| POST | `/maps-trip-feedback` |  |  | domain.domainModels.map.TripFeedbackRequest | my.x<java.lang.Void |
| GET | `/places/v1/maps/api/geocode/json` |  | latlng |  | search.GetGeoCodedPlaceDetailResponse |
| GET | `/places/v1/maps/api/place/autocomplete/json` |  | input, location |  | search.SearchPlacesResponse |
| GET | `/places/v1/maps/api/place/details/json` |  | place_id |  | search.GetPlaceDetailResponse |
| POST | `/roadside-assist/api/ev-charging/pricing/get-pricing-configs` |  |  | data.dataModels.map.hypercharger.OlaChargerPricesBody | map.hypercharger.ConfigValues |
| GET | `/thor-stc/api/config/v5/home` | X-Model-Name, X-Model-Manufacturer, X-Model-Version, X-Model-Battery |  |  | nq.c<homeMetaData.HomeConfigResponseData |
| POST | `/thor-stc/hyper-chargers/users/feedback` |  |  | domain.domainModels.home.InAppRatingSubmitApiRequest | nq.c<home.InAppRatingSubmitApiResponse |
| POST | `/thor/soteria/otp/generate` |  |  | data.dataModels.companion.GenerateOtpRequestBody | companion.GenerateOtpResponseData |
| POST | `/thor/soteria/otp/verify` |  |  | data.dataModels.companion.VerifyOtpRequestBody | my.x<xu.p |
| PUT | `/thor/v1/profile/force/pin` |  |  | data.dataModels.companion.ForceUpdateScooterPasscodeRequestBody | companion.CommandResponseData |
| PUT | `/thor/v1/profile/settings/{uuid}` |  |  | data.dataModels.vehicleControl.ControlUpdateRequestBody | companion.CommandResponseData |
| POST | `/thor/v1/value/addon/product/free-trial-update` |  |  | domain.domainModels.techPack.FeaturePackUpdateRequest | my.x<xu.p |
| PUT | `/thor/v1/vehicle/name` |  |  | data.dataModels.companion.SetScooterNameRequestBody | companion.CommandResponseData |
| PUT | `/thor/v2/consumer/2w/device/register` |  |  | domain.domainModels.appInit.RegisterDeviceBody | my.x<xu.p |
| POST | `/v1/api/debug` |  |  | data.dataModels.companion.PostMacAddressRequestBody | nq.c<xu.p |
| GET | `/v1/avatar/data/checkstatus/{uuid}` |  | last_attempt |  | companion.CommandResponseData |
| POST | `/v1/commander/issuecommand` |  |  | data.dataModels.command.NotificationCommandRequestBody | postpurchase.IssueCommandResponse |
| GET | `/v1/custom-drive-mode` |  |  |  | scooterSettings.DiyDataResponse |
| PUT | `/v1/custom-drive-mode` |  |  | data.dataModels.scooterSettings.CustomModeData | nq.c<java.lang.String |
| PATCH | `/v1/custom-drive-mode/adaptive-boost` |  |  | domain.domainModels.scooterSettings.TurboBoostToggleSettingRequest | nq.c<java.lang.String |
| PATCH | `/v1/custom-drive-mode/toggle-settings` |  |  | java.util.Map | nq.c<java.lang.String |
| POST | `/v1/ev/users/otp/generate` |  |  | data.dataModels.resetPassCode.GenerateOtpResetTransferRequestBody | resetPassCode.ResetPassCodeOtpGenerateResponse |
| POST | `/v1/ev/users/otp/verify` | verification_id |  | data.dataModels.resetPassCode.VerifyOtpResetTransferRequestBody | my.x<java.lang.Void |
| GET | `/v1/locations` |  | uda_uuid, since, till |  | map.PushedLocationResponseData |
| POST | `/v1/locations` |  | uda_uuid | data.dataModels.map.SendLocationRequestData | map.SendLocationResponse |
| POST | `/v1/locations/directions` | X-Client-Id | origin, destination, key, alternatives, overview, steps, mode, traffic_metadata, step_geo, leg_geo, waypoints |  | routeDetails.RouteDetailResponse |
| GET | `/v1/oauth2/channel/token` | Authorization |  |  | map.JwtTokenResponseData |
| GET | `/v1/profiles` |  |  |  | nq.c<scooterAccess.GetProfilesResponse |
| POST | `/v1/profiles/resend-invite` | SEC_UDA_UUID |  |  | nq.c<scooterAccess.CreateSecondaryProfileResponse |
| PUT | `/v1/road-trip-mode/groups` | feature_token |  | data.dataModels.map.GroupRequest | map.GroupResponse |
| GET | `/v1/road-trip-mode/groups/invite` |  | group_uuid |  | map.GroupInviteResponse |
| PUT | `/v1/road-trip-mode/groups/invite/accept` |  |  | data.dataModels.map.AcceptGroupInviteRequest | map.AcceptGroupInviteResponse |
| GET | `/v1/road-trip-mode/groups/invite/details` |  | invite_uuid |  | map.GroupInviteDetailsResponse |
| GET | `/v1/road-trip-mode/groups/trips/details` | feature_token |  |  | map.GroupTripsResponse |
| PUT | `/v1/road-trip-mode/groups/users` | feature_token |  | data.dataModels.map.GroupUserRequest | map.GroupDetailsResponse |
| GET | `/v1/road-trip-mode/groups/{group_uuid}` | feature_token |  |  | map.GroupDetailsResponse |
| PUT | `/v1/road-trip-mode/trips` | feature_token |  | data.dataModels.map.TripRequest | map.TripResponse |
| GET | `/v1/road-trip-mode/trips/{trip-uuid}` | feature_token |  |  | map.TripDetailsResponse |
| GET | `/v1/users/bess/info` |  |  |  | bess.UserBatteryInfoResponseData |
| GET | `/v1/users/locations/recently-searched-locations` | X-Client-Id, Authorization |  |  | nq.c<map.RecentLocationResponseData |
| POST | `/v1/users/locations/recently-searched-locations` | X-Client-Id, Authorization |  | data.dataModels.map.CreateRecentRequest | nq.c<map.CreateRecentResponse |
| GET | `/v1/users/orders/validity` |  | lastSixDigits |  | resetPassCode.VerifyOrderIdResponse |
| POST | `/v1/users/profiles/channel/profile-specific-actions/` | verification_id |  | data.dataModels.resetPassCode.ResetPassCodeBody | resetPassCode.ResetPassCodeResponse |
| GET | `/v1/users/profiles/channel/profile-specific-actions/{RESET_PASSCODE}/requests/{requestUUID}/status` |  |  |  | resetPassCode.ResetPassCodePollingResponse |
| GET | `/v1/users/profiles/channel/profile-specific-actions/{VEHICLE_ACCESS_TRANSFER}/requests/{requestUUID}/status` |  |  |  | resetPassCode.TransferScooterAccessPollingResponse |
| POST | `/v1/vehicle/feature/command` |  |  | data.dataModels.scooterSettings.FeatureToggleRequest | scooterSettings.FeatureToggleResponse |
| POST | `/v1/vehicle/features/sync-status` |  |  | data.dataModels.scooterSettings.SyncStatusRequest | scooterSettings.SyncStatusResponse |
| GET | `/v1/vehicles/location` |  | uda_uuid |  | map.ScooterLocationResultData |
| POST | `/v2/avatar/profiles` |  |  | data.dataModels.scooterAccess.CreateSecondaryProfileRequestBody | nq.c<scooterAccess.CreateSecondaryProfileResponse |
| GET | `/v3/driver/docs/get` | accept |  |  | nq.c<document.DocumentUploadResponse |
| POST | `/voltron/api/v1/hyper-chargers/search/` |  |  | data.dataModels.map.hypercharger.SearchRequest | map.hypercharger.ChargerResponse |
| GET | `api/config/v2/poll/vehicle/statistics` |  |  |  | nq.c<companion.ScooterStatusResponseData |
| GET | `api/config/v6/configurations` | config_type, client |  |  | common.ProfileMenuResultData |
| GET | `api/contact/v1/city-codes` |  |  |  | referrals.CityCodeReferralResponse |
| GET | `api/oms/v1/referral/ranking/getTop3ReferralRankings` | X-OEM-TOKEN-tenant_id |  |  | referrals.ReferralTop3Response |
| GET | `api/oms/v1/referral/ranking/getUserReferrerDetails` | X-OEM-TOKEN-tenant_id |  |  | referrals.ReferralUserDetailsResponse |
| POST | `api/oms/v1/referral/ranking/send/reminder` |  | id |  | referrals.ReminderReferralResponse |
| POST | `api/oms/v2/orders/referrals` |  |  | data.dataModels.referrals.SendReferralRequestBody | referrals.SendReferralResponse |
| GET | `places/v1/maps/api/place/get_by_layers/json/` |  | location, radius, layers, strictbounds, addendum, limit, page |  | map.hypercharger.HyperChargersResponse |
| GET | `thor-stc/api/config/v1/feature/preferences` |  |  |  | nq.c<common.UpdateCalibrationRequest |
| GET | `thor-stc/api/config/v3/configurations` | config_type, accept, client |  |  | nq.c<java.util.List<document.DocumentConfig |
| GET | `thor-stc/v1/add-ons/OLA_CARE/info` |  | benefits |  | addons.BenefitsData |
| GET | `thor-stc/v1/add-ons/OLA_CARE/products/{productType}/policy-details'` |  |  |  | addons.PolicyDetsData |
| GET | `thor-stc/v1/ride-stats/daily-aggregation` |  | startTime, scooterVariant |  | nq.c<rideStats.DailyRideDetailData |
| POST | `thor-stc/v1/ride-stats/energy-insights/search` |  |  | java.lang.Object | nq.c<java.util.List<rideStats.EnergyInsightsInfoResponse |
| POST | `thor-stc/v1/users/initiate-profile-change` |  |  | data.dataModels.editProfile.GenerateOtpAndEmailVerificationBody | editProfile.GenerateOtpAndEmailVerificationResponse |
| GET | `thor-stc/v1/users/onboarding-by-order-id` | order-id, X-User-Theme |  |  | onBoarding.OnBoardingResponseData |
| GET | `thor-stc/v1/users/onboarding-by-user-id` |  |  |  | onBoarding.OnBoardingResponseData |
| POST | `thor-stc/v1/users/profiles/channel/settings/` |  |  | data.dataModels.scooterAccess.CreateAccessControlGeoFenceRequest | scooterAccess.CreateGeoFenceSettingResponse |
| GET | `thor-stc/v1/users/profiles/channel/settings/MAPS_SETTINGS_ENABLE` | X-SECONDARY-UDA-UUID |  |  | map.MapSettings |
| GET | `thor-stc/v1/users/profiles/channel/settings/RIDE_RESTRICTIONS` | X-SECONDARY-UDA-UUID |  |  | scooterAccess.RideRestrictionsResponse |
| GET | `thor-stc/v1/users/profiles/channel/settings/SETTINGS` | X-SECONDARY-UDA-UUID, uda_uuid |  |  | scooterSettings.SettingsResponseData |
| PATCH | `thor-stc/v1/users/profiles/channel/settings/{RIDE_RESTRICTIONS}/items/{itemId}` |  |  | data.dataModels.scooterAccess.ToggleRideRestrictionSettingRequest | scooterAccess.ToggleRideRestrictionSettingResponse |
| PUT | `thor-stc/v1/users/profiles/channel/settings/{RIDE_RESTRICTIONS}/items/{itemId}` |  |  | data.dataModels.scooterAccess.UpdateRideRestrictionModeRequest | scooterAccess.UpdateRideRestrictionModeResponse |
| GET | `thor-stc/v1/users/profiles/channel/settings/{settingsId}` | X-SECONDARY-UDA-UUID |  |  | nq.c<safetyAndSecurity.SafetyAndSecurityOptionsResponse |
| PATCH | `thor-stc/v1/users/profiles/channel/settings/{settingsId}/items/{type}` |  |  | data.dataModels.safetyAndSecurity.UpdateSafetyAndSecurityOptionBody | nq.c<xu.p |
| POST | `thor-stc/v1/users/profiles/phone-num-change-verification` |  |  | data.dataModels.editProfile.VerifyOtpRequestBody | editProfile.VerifyOtpResponse |
| GET | `thor-stc/v1/users/secondary-users/profiles/channel/settings/RIDE_RESTRICTIONS` |  |  |  | scooterAccess.RideRestrictionsResponse |
| GET | `thor-stc/v1/users/secondary-users/profiles/channel/settings/SAFETY_AND_SECURITY_SETTINGS` |  |  |  | nq.c<safetyAndSecurity.SafetyAndSecurityOptionsResponse |
| GET | `thor-stc/v1/users/vehicles/batteryConsumptionStatistics` |  |  |  | nq.c<rideStats.BatteryConsumptionStatisticsResponse |
| GET | `thor-stc/v1/users/vehicles/batteryConsumptionStatistics/timeBased` |  |  |  | nq.c<rideStats.BatteryStatisticsTimeBasedResponseData |
| GET | `thor-stc/v2/add-ons/Content/info` |  |  |  | referrals.ReferralContentResponse |
| GET | `thor-stc/v2/add-ons/items` |  |  |  | addons.GetAddOnsResponseData |
| POST | `thor-stc/v2/consumer/2w/auth` |  | anonymousUser | data.dataModels.user.UserAuthToken | nq.c<auth.AuthenticateConsumerSerializedData |
| GET | `thor/api/config/v1/configurations` | config_type, client |  |  | config.AppConfigResult |
| PUT | `thor/api/config/v1/feature/preferences` |  |  | data.dataModels.common.UpdateCalibrationRequest | nq.c<xu.p |
| GET | `thor/api/config/v1/forceUpdate` | client |  |  | nq.c<appInit.ForceUpdateData |
| GET | `thor/api/config/v1/settings/notificationcentre` |  |  |  | nq.c<scooterSettings.NotificationCentreResponseData |
| POST | `thor/v1/bootstrap/getlocale` |  |  |  | nq.c<appInit.LocationResultData |
| PUT | `thor/v1/consumer/2w/communications` | X-OEM-TOKEN-tenant_id, X-OEM-TOKEN-email |  | domain.domainModels.login.CommPrefRequest | common.ConsumerData |
| PUT | `thor/v1/consumer/2w/logout` |  |  |  | my.x<xu.p |
| POST | `thor/v1/consumer/2w/token/refresh` | X-REFRESH-TOKEN |  |  |  |
| GET | `thor/v1/consumer/2w/user` | X-OEM-TOKEN-tenant_id | response_type |  | common.ConsumerData |
| POST | `thor/v1/profile/pin` |  |  | data.dataModels.companion.SetScooterPasscodeRequestBody | my.x<xu.p |
| PUT | `thor/v1/profile/pin` |  |  | data.dataModels.companion.ChangeScooterPasscodeRequestBody | companion.CommandResponseData |
| PUT | `thor/v1/profile/validate/pin` |  |  | data.dataModels.companion.ValidateScooterPasscodeRequestBody | my.x<xu.p |
| POST | `thor/v1/strength` |  |  | data.dataModels.companion.PasscodeStrengthRequestBody | nq.c<companion.CheckPasscodeStrengthData |
| GET | `thor/v1/value/addon/product/getDetails` |  | vin, source, provide-pricing |  | techPack.ProductPricingDetailsData |
| GET | `thor/v1/vehicle/info` |  |  |  | nq.c<companion.ScooterInfoResponseData |
| GET | `v1/add-ons/feature-pack/transaction/details` |  | vin, source, provide-transaction |  | techPack.ProductTransactionResponseData |
| GET | `v1/feature-pack/categories` |  |  |  | techPack.TechPackResponse |
| GET | `v1/location-sharing/link` |  | sharing_time_min |  | nq.c<map.LiveLinkSharingData |
| GET | `v1/ride-stats/achievements` |  |  |  | rideStats.AchievementsData |
| GET | `v1/ride-stats/details` |  | start_time |  | nq.c<rideStats.RideDetailsData |
| POST | `v1/ride-stats/history/search` |  |  | data.dataModels.rideStats.RideHistorySearchRequest | nq.c<rideStats.GetRideHistoryData |
| POST | `v1/ride-stats/search` |  |  | data.dataModels.rideStats.RideHistorySearchCriteriaRequest | nq.c<rideStats.AllTimeRideStatsData |
| PUT | `v1/service-mode/rating` |  |  | domain.domainModels.servicemode.ServiceRatingRequestModel | nq.c<java.lang.String |
| POST | `v1/tokens/initialize` |  |  | java.util.Map | my.x<com.olacabs.login.network.model.AuthSessionResponse |
| GET | `v1/users/2w/emergency/contacts/` |  |  |  | emergencyContact.EmergencyContactRes |
| POST | `v1/users/2w/emergency/contacts/` |  |  | data.dataModels.emergencyContact.EmergencyContacts | emergencyContact.EmergencyContactRes |
| GET | `v1/users/2w/emergency/sos/` |  |  |  | emergencyContact.SOSSettingResponse |
| PUT | `v1/users/2w/emergency/sos/` |  | sos_enabled |  | emergencyContact.SOSSettingResponse |
| POST | `v1/users/actions` |  |  | data.dataModels.safetyAndSecurity.SendAlertBody | nq.c<xu.p |
| POST | `v1/users/feeds` |  |  | data.dataModels.homeMetaData.ConnectionStatusRequestBodyData | nq.c<xu.p |
| POST | `v1/users/generic/capp` |  |  | domain.domainModels.common.MissedPacketRequest | my.x<xu.p |
| GET | `v2/add-ons/{productType}/products` |  |  |  | addons.GetOlaCareProductsResponseData |
| GET | `v2/users/onboarding-by-profile-id` | X-UDA-UUID |  |  | onBoarding.OnBoardingProfileResponseData |
| GET | `v2/users/orders/info` |  |  |  | onBoarding.OrdersInfoResponseData |
| GET | `v3/config/new` |  |  |  | my.x<com.olacabs.login.network.model.ConfigurationResponse |
| GET | `v3/user/call_user` |  |  |  | my.x<com.olacabs.login.network.model.VerifyMobileResponse |
| POST | `v3/user/login` |  |  | java.util.Map | my.x<com.olacabs.login.network.model.LoginResponse |
| POST | `v4/user/confirm_login` |  |  | java.util.Map | my.x<com.olacabs.login.network.model.LoginResponse |
| POST | `v4/user/create_user_account` |  |  | java.util.Map | my.x<com.olacabs.login.network.model.CreateUserResponse |
| GET | `v4/user/get_ivr_status` |  |  |  | my.x<com.olacabs.login.network.model.IvrPollResponse |
| POST | `v4/user/initiate_login_signup` |  |  | java.util.Map | my.x<com.olacabs.login.network.model.VerifyMobileResponse |
| POST | `v4/user/reactivate_account` |  |  | java.util.Map | my.x<com.olacabs.login.network.model.VerifyOTPResponse |
| POST | `v4/user/resetPassword` |  |  | java.util.Map | my.x<com.olacabs.login.network.model.ForgotPasswordResponse |
| POST | `v4/user/trigger_ivr` |  |  | java.util.Map | my.x<com.olacabs.login.network.model.HttpsErrorCodes |
| POST | `v4/user/verify_login_signup_otp` |  |  | java.util.Map | my.x<com.olacabs.login.network.model.VerifyOTPResponse |

## Vehicle status payload (`ScooterStatusResponseData`)

`GET api/config/v2/poll/vehicle/statistics` returns the live scooter snapshot:

`battery_soc`, `range` (object with `rangeEcoAi`/`rangeSportAi`/`rangeHyperAi`/`rangeAi`), `home_range`,
`charging_status`, `time_to_full_charge`, `time_to_80_charge`, `lock_status`, `vehicle_status`, `vehicle_mode`,
`side_stand_status`, `trunk_status`, `regen_status`, `is_connected`, `is_vehicle_tampered`, `is_vehicle_fall_detected`,
`latitude`/`longitude`/`location`, `odo_details` (`odo_in_km`, `co2_save`, `fuel_save`, `cost_save`), `last_updated`,
`sleep_state`, `ota_status`, `bt_status`, `active_profile_name`, `tech_pack_status`.

`GET thor/v1/vehicle/info` adds identity: `vehicle_name`, `vehicle_variant`, `vehicle_color`, `registration_number`,
`chasis_number`, `bluetooth_address`, `wifi_address`, `dash_software_version`, `purchased_on`, `image`.

## Observations vs unknowns

- Observed: paths, verbs, headers, request/response model field names, auth sequence.
- Unknown: exact JSON of the auth bootstrap (`v1/tokens/initialize` payload depends on OEM SDK state),
  server-side validation, and any request signing. No signing interceptor exists in the decompiled code —
  authentication is purely the `X-ACCESS-TOKEN` header.
- Split APK native code (`libcpp_code.so`) was not analysed; it is not involved in HTTP auth.
