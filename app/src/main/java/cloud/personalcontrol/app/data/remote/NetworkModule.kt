package cloud.personalcontrol.app.data.remote

import cloud.personalcontrol.app.BuildConfig
import cloud.personalcontrol.app.data.local.TokenStore
import cloud.personalcontrol.app.data.model.LoginResponse
import cloud.personalcontrol.app.data.model.RefreshTokenRequest
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {

    private const val HEADER_CLIENT_TYPE = "X-Client-Type"
    private const val CLIENT_TYPE_MOBILE = "mobile"

    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun createApi(tokenStore: TokenStore): PersonalControlApi {
        val mediaType = "application/json; charset=utf-8".toMediaType()

        // Cliente auxiliar sem Authenticator para evitar loop durante o /auth/refresh
        val refreshClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        val authHeaderInterceptor = Interceptor { chain ->
            val original = chain.request()
            val builder = original.newBuilder()
                .header(HEADER_CLIENT_TYPE, CLIENT_TYPE_MOBILE)

            val accessToken = tokenStore.getAccessToken()
            if (!accessToken.isNullOrBlank() && original.header("Authorization") == null) {
                builder.header("Authorization", "Bearer $accessToken")
            }

            chain.proceed(builder.build())
        }

        val tokenAuthenticator = TokenRefreshAuthenticator(
            tokenStore = tokenStore,
            refreshClient = refreshClient,
            json = json,
            baseUrl = BuildConfig.API_BASE_URL,
        )

        val clientBuilder = OkHttpClient.Builder()
            .addInterceptor(authHeaderInterceptor)
            .authenticator(tokenAuthenticator)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            clientBuilder.addInterceptor(logging)
        }

        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(clientBuilder.build())
            .addConverterFactory(json.asConverterFactory(mediaType))
            .build()
            .create(PersonalControlApi::class.java)
    }
}

private class TokenRefreshAuthenticator(
    private val tokenStore: TokenStore,
    private val refreshClient: OkHttpClient,
    private val json: Json,
    private val baseUrl: String,
) : Authenticator {

    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        // Evita tentar refresh em rotas de auth ou em loop infinito
        val path = response.request.url.encodedPath
        if (path.endsWith("/auth/login") || path.endsWith("/auth/refresh")) {
            return null
        }
        if (responseCount(response) >= 2) {
            return null
        }

        val failedAccessToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

        synchronized(lock) {
            val currentAccessToken = tokenStore.getAccessToken()
            // Se outra thread já renovou o token, apenas reenvia com o novo
            if (!currentAccessToken.isNullOrBlank() && currentAccessToken != failedAccessToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccessToken")
                    .build()
            }

            val refreshToken = tokenStore.getRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                tokenStore.clearTokens()
                return null
            }

            val payload = json.encodeToString(RefreshTokenRequest.serializer(), RefreshTokenRequest(refreshToken))
            val refreshUrl = "${baseUrl.trimEnd('/')}/auth/refresh"
            val refreshRequest = Request.Builder()
                .url(refreshUrl)
                .header("X-Client-Type", "mobile")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val refreshResponse = runCatching { refreshClient.newCall(refreshRequest).execute() }.getOrNull()
                ?: return null

            refreshResponse.use { res ->
                if (!res.isSuccessful) {
                    tokenStore.clearTokens()
                    return null
                }

                val body = res.body?.string() ?: return null
                val parsed = runCatching {
                    json.decodeFromString(LoginResponse.serializer(), body)
                }.getOrNull() ?: return null

                tokenStore.saveTokens(parsed.accessToken, parsed.refreshToken)

                return response.request.newBuilder()
                    .header("Authorization", "Bearer ${parsed.accessToken}")
                    .build()
            }
        }
    }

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
