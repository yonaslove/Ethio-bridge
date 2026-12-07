package et.ethiobridge.app.data.api

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor : Interceptor {
    @Volatile
    var token: String? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath
        val isPublicAuth = path.endsWith("/auth/login") ||
            path.endsWith("/auth/register") ||
            path.endsWith("/auth/forgot-password") ||
            path.endsWith("/auth/refresh")

        val requestBuilder = originalRequest.newBuilder()
        if (!isPublicAuth) {
            token?.let {
                if (!it.startsWith("offline-") && !it.startsWith("social-")) {
                    requestBuilder.header("Authorization", "Bearer $it")
                }
            }
        }

        val response = chain.proceed(requestBuilder.build())
        if (response.code == 401 && !isPublicAuth) {
            // Clear expired Render in-memory session token automatically
            token = null
        }
        return response
    }
}
