package com.ola.companion.data

import com.ola.companion.data.api.RefreshApi
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Refreshes the OEM token on HTTP 401, mirroring the original's ServiceAuthenticator
 * but with the fixes the research called for: a single shared instance (so its lock
 * is global across every data client), a one-retry guard, and no discarded-result
 * retry bug.
 *
 * Must be the same instance on every client that sends `X-ACCESS-TOKEN`, so the lock
 * serialises refreshes. The refresh client itself must NOT carry this authenticator.
 */
class TokenAuthenticator(
    private val tokenStore: TokenStore,
    private val refreshApiProvider: () -> RefreshApi,
) : Authenticator {

    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        // One retry per request: if we already attached a token once, give up.
        if (responseCount(response) >= 2) return null
        val sentToken = response.request.header("X-ACCESS-TOKEN")

        synchronized(lock) {
            val current = tokenStore.oemAuthToken?.takeUnless(String::isBlank) ?: return null
            // Another thread already rotated the token while we waited: just reuse it.
            if (current != sentToken) return retryWith(response.request, current)

            val refreshToken = tokenStore.oemRefreshToken?.takeUnless(String::isBlank)
                ?: return forceLogout()

            val fresh = runCatching { refreshApiProvider().refresh(refreshToken).execute() }
                .getOrElse {
                    // Network failure: keep the session, let the 401 surface so the
                    // user can retry when back online. No forced logout.
                    AppLog.e("auth", "token refresh network error", it)
                    return null
                }

            val data = fresh.body()?.data
            val newAccess = data?.accessToken?.takeUnless(String::isBlank)
            return when {
                fresh.isSuccessful && newAccess != null -> {
                    tokenStore.updateOemTokens(newAccess, data.refreshToken)
                    AppLog.i("auth", "token refreshed after 401")
                    retryWith(response.request, newAccess)
                }
                // Refresh token itself rejected -> session is dead, return to login.
                fresh.code() == 401 || (fresh.isSuccessful && data == null) -> {
                    AppLog.e("auth", "token refresh rejected (${fresh.code()}); forcing logout")
                    forceLogout()
                }
                // 5xx / other: keep the session and surface the error; the user can retry.
                else -> {
                    AppLog.e("auth", "token refresh failed ${fresh.code()}")
                    null
                }
            }
        }
    }

    private fun forceLogout(): Request? {
        tokenStore.signalForcedLogout()
        return null
    }

    private fun retryWith(request: Request, token: String): Request =
        request.newBuilder()
            .header("X-ACCESS-TOKEN", token)
            .build()

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
