package com.ola.companion.data

import okhttp3.Interceptor
import okhttp3.Response
import okio.Buffer

/**
 * Verbose logger for the auth host only: prints each request's exact JSON body and,
 * on failure, the error response. Lets a remote log confirm the precise bytes the
 * app sends during login. Request bodies carry the mobile number and device UUIDs;
 * successful responses are not logged, so session tokens never reach the log.
 */
class AuthBodyLogger : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val hasAuth = request.header("authorization") != null
        val body = request.body?.let { body ->
            val buffer = Buffer()
            body.writeTo(buffer)
            buffer.readUtf8()
        } ?: ""
        AppLog.d("auth", "${request.method} ${request.url.encodedPath} auth=$hasAuth body=$body")

        val response = chain.proceed(request)
        if (!response.isSuccessful) {
            val peek = response.peekBody(2048).string()
            AppLog.e("auth", "${response.code} ${request.url.encodedPath} resp=$peek")
        }
        return response
    }
}
