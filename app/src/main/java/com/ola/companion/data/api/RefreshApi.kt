package com.ola.companion.data.api

import com.ola.companion.data.model.RefreshTokenResponse
import retrofit2.Call
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * The OEM token refresh, used by the OkHttp [com.ola.companion.data.TokenAuthenticator]
 * on a 401. The original sends no body; the refresh token travels in a header.
 */
interface RefreshApi {
    @POST("thor/v1/consumer/2w/token/refresh")
    fun refresh(@Header("X-REFRESH-TOKEN") refreshToken: String): Call<RefreshTokenResponse>
}
