package com.ola.companion.data.model

import com.google.gson.annotations.SerializedName

/** Server envelope used by most KongService endpoints (`nq.c<T>` in the original). */
data class ApiEnvelope<T>(
    @SerializedName("status") val status: String? = null,
    @SerializedName("status_code") val statusCode: Int? = null,
    @SerializedName("message") val message: String? = null,
    // The real Kong envelope carries human-facing error text here (nq.c).
    @SerializedName("title") val title: String? = null,
    @SerializedName("display_message") val displayMessage: String? = null,
    @SerializedName("result") val result: T? = null,
    @SerializedName("data") val data: T? = null,
) {
    val payload: T? get() = result ?: data

    /** Server-provided error text, preferring the field the original shows first. */
    val errorText: String? get() = displayMessage?.takeUnless(String::isBlank)
        ?: message?.takeUnless(String::isBlank)
        ?: title?.takeUnless(String::isBlank)
}

data class AuthSessionResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("session_tokens") val sessionTokens: SessionTokens? = null,
)

data class Session(
    @SerializedName("id") val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("account_type") val accountType: String? = null,
    @SerializedName("company_id") val companyId: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("expiry_time") val expiryTime: Long? = null,
    @SerializedName("created_at") val createdAt: Long? = null,
)

data class VerifyMobileResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("text") val text: String? = null,
    @SerializedName("request_type") val requestType: String? = null,
    @SerializedName("session") val session: Session? = null,
    @SerializedName("referralCode") val referralCode: String? = null,
)

data class VerifyOtpResponse(
    @SerializedName("auth_key") val authKey: String? = null,
    @SerializedName("session") val session: Session? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("text") val text: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("request_type") val requestType: String? = null,
    // The SDK branches on next_screen after a SUCCESS status; "booking" is the
    // normal logged-in path. Other values route to flows this app does not run.
    @SerializedName("next_screen") val nextScreen: String? = null,
    @SerializedName("login_allowed") val loginAllowed: Boolean? = null,
)

data class LoginResponse(
    @SerializedName("auth_key") val authKey: String? = null,
    @SerializedName("session") val session: Session? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("text") val text: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("request_type") val requestType: String? = null,
    @SerializedName("login_allowed") val loginAllowed: Boolean? = null,
    @SerializedName("deviceid_mandatory") val deviceIdMandatory: Boolean? = null,
)

/**
 * Response of `POST thor/v1/consumer/2w/token/refresh`.
 * The original reads only `data.access_token` / `data.refresh_token`.
 */
data class RefreshTokenResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("data") val data: RefreshTokenData? = null,
)

data class RefreshTokenData(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
)

data class VehicleAuthRequest(
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("auth_key") val authKey: String? = null,
    @SerializedName("mobile") val mobile: String? = null,
)

data class VehicleAuthResponse(
    @SerializedName("oem_auth_token") val oemAuthToken: String? = null,
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("uda_uuid") val udaUuid: String? = null,
)

data class FeatureCommandRequest(
    @SerializedName("command") val command: String,
    @SerializedName("value") val value: String? = null,
    @SerializedName("uda_uuid") val udaUuid: String? = null,
)

data class CommandResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("command_id") val commandId: String? = null,
)

data class ScooterLocation(
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("horizontal_accuracy") val horizontalAccuracy: Double? = null,
    @SerializedName("last_updated") val lastUpdated: Long? = null,
)

/** Shape captured from v4/user/initiate_login_signup. */
data class InitiateLoginRequest(
    @SerializedName("tenant") val tenant: String = "ola-login-sdk",
    @SerializedName("gamification_enabled") val gamificationEnabled: Boolean = false,
    @SerializedName("mobile") val mobile: String,
    @SerializedName("country_code") val countryCode: String = "IN",
    @SerializedName("adfv") val adfv: String,
    @SerializedName("login_source") val loginSource: String = "ola_electric",
    @SerializedName("install_id") val installId: String,
    @SerializedName("device_model") val deviceModel: String,
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("dialing_code") val dialingCode: String = "+91",
)

data class InitiateLoginResponse(
    @SerializedName("mobile") val mobile: String? = null,
    // The Android SDK models verification_id as a String; a non-numeric id would
    // make Gson throw if this were a Long.
    @SerializedName("verification_id") val verificationId: String? = null,
    @SerializedName("dialing_code") val dialingCode: String? = null,
    @SerializedName("is_new_user") val isNewUser: Boolean? = null,
    @SerializedName("next_screen") val nextScreen: String? = null,
    @SerializedName("request_type") val requestType: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("text") val text: String? = null,
    @SerializedName("timer") val timer: Int? = null,
    @SerializedName("ext_user_id") val extUserId: String? = null,
)

data class VerifyOtpRequest(
    @SerializedName("device_model") val deviceModel: String,
    @SerializedName("install_id") val installId: String,
    @SerializedName("code") val code: String,
    @SerializedName("tenant") val tenant: String = "ola-login-sdk",
    @SerializedName("login_source") val loginSource: String = "ola_electric",
    @SerializedName("mobile") val mobile: String,
    @SerializedName("verification_id") val verificationId: String,
    @SerializedName("country_code") val countryCode: String = "IN",
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("adfv") val adfv: String,
)

/** Body of the OEM exchange: the Ola session id and its refresh token. */
data class OemTokenExchangeRequest(
    @SerializedName("ola_refresh_token") val olaRefreshToken: String,
    @SerializedName("ola_auth_token") val olaAuthToken: String,
)

data class OemTokenExchangeResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("data") val data: OemTokenData? = null,
)

data class OemTokenData(
    @SerializedName("tenant") val tenant: String? = null,
    @SerializedName("oem_auth_token") val oemAuthToken: String? = null,
    @SerializedName("oem_refresh_token") val oemRefreshToken: String? = null,
    // Server sends a String ("SIGN_UP"); a Boolean here makes Gson throw on parse.
    @SerializedName("oem_user_created") val oemUserCreated: String? = null,
    @SerializedName("utm_uuid") val utmUuid: String? = null,
    @SerializedName("app_mode") val appMode: String? = null,
)

/** `v1/tokens/initialize` returns session_tokens, not the generic envelope. */
data class SessionTokens(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("auth_configs") val authConfigs: List<AuthConfig>? = null,
)

data class AuthConfig(
    @SerializedName("provider") val provider: String? = null,
    @SerializedName("id") val id: Long? = null,
)
