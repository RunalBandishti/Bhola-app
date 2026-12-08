package com.ola.companion.data.api

import com.ola.companion.data.model.AuthSessionResponse
import com.ola.companion.data.model.InitiateLoginRequest
import com.ola.companion.data.model.InitiateLoginResponse
import com.ola.companion.data.model.OemTokenExchangeRequest
import com.ola.companion.data.model.OemTokenExchangeResponse
import com.ola.companion.data.model.VerifyOtpRequest
import com.ola.companion.data.model.VerifyOtpResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

/**
 * Auth API on the separate auth host. Headers are applied by
 * [com.ola.companion.data.AuthInterceptor].
 */
interface AuthApi {

    @POST("v1/tokens/initialize")
    suspend fun initializeSession(
        @Query("unique_id") uniqueId: String,
        @Query("tenant") tenant: String = "ola-login-sdk",
        @Query("device_id") deviceId: String,
        @Query("login_source") loginSource: String = "ola_electric",
        @Query("install_id") installId: String,
        @Body body: Map<String, String>,
    ): Response<AuthSessionResponse>

    @POST("v4/user/initiate_login_signup")
    suspend fun initiateLoginSignup(
        @Query("login_source") loginSource: String = "ola_electric",
        @Query("tenant") tenant: String = "ola-login-sdk",
        @Body body: InitiateLoginRequest,
    ): Response<InitiateLoginResponse>

    @POST("v4/user/verify_login_signup_otp")
    suspend fun verifyLoginOtp(
        @Query("tenant") tenant: String = "ola-login-sdk",
        @Query("login_source") loginSource: String = "ola_electric",
        @Body body: VerifyOtpRequest,
    ): Response<VerifyOtpResponse>
}

/**
 * The OEM token exchange runs against the data gateway, not the auth host.
 */
interface TokenExchangeApi {

    @PUT("thor/v2/consumer/2w/device/register")
    suspend fun registerDevice(@Body body: Map<String, String> = emptyMap()): Response<Unit>

    @POST("thor-stc/v2/consumer/2w/auth")
    suspend fun exchangeOemToken(@Body body: OemTokenExchangeRequest): Response<OemTokenExchangeResponse>
}
