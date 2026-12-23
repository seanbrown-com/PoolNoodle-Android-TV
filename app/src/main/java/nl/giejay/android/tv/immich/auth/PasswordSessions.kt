package nl.giejay.android.tv.immich.auth

import arrow.core.Either
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import nl.giejay.android.tv.immich.api.serializer.ApiJson
import nl.giejay.android.tv.immich.shared.prefs.normalizeHostName
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject

private const val TIMEOUT_SECONDS = 12L
private const val UNAUTHORIZED = 401
private const val RATE_LIMITED = 429
private const val BAD_REQUEST = 400
private val TOKEN = Regex("[A-Za-z0-9_+/=-]+")

@Serializable
private class LoginBody(val email: String, val password: String)

@Serializable
private class LoginResponse(val accessToken: String)

enum class LoginError { ADDRESS, REQUIRED, REJECTED, UNREACHABLE, RESPONSE, STORAGE, RATE_LIMIT }

internal fun loginHost(input: String): String? {
    val host = normalizeHostName(input.trim()).removeSuffix("/api")
    val url = host.toHttpUrlOrNull() ?: return null
    return host.takeIf {
        url.username.isEmpty() && url.password.isEmpty() && "://" in it &&
            it.none(Char::isWhitespace) && !input.trim().any(Char::isWhitespace)
    }
}

/** Login uses a fresh, non-logging client. Never replay a password at a redirect target. */
class PasswordSessions @Inject constructor() {
    private val client = OkHttpClient.Builder()
        .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    suspend fun login(host: String, email: String, password: String): Either<LoginError, String> =
        withContext(Dispatchers.IO) {
            val server = loginHost(host) ?: return@withContext Either.Left(LoginError.ADDRESS)
            if (email.isBlank() || password.isEmpty()) return@withContext Either.Left(LoginError.REQUIRED)
            val json = ApiJson.encodeToString(LoginBody(email.trim(), password))
            val request = request(server, "login").post(json.toRequestBody("application/json".toMediaType())).build()
            try {
                client.newCall(request).execute().use { response ->
                    when {
                        response.code == RATE_LIMITED -> Either.Left(LoginError.RATE_LIMIT)
                        response.code in listOf(UNAUTHORIZED, BAD_REQUEST) -> Either.Left(LoginError.REJECTED)
                        !response.isSuccessful -> Either.Left(LoginError.RESPONSE)
                        else -> token(response.body?.string().orEmpty())
                    }
                }
            } catch (_: IOException) {
                Either.Left(LoginError.UNREACHABLE)
            }
        }

    private fun token(json: String): Either<LoginError, String> = try {
        val token = ApiJson.decodeFromString<LoginResponse>(json).accessToken
        if (TOKEN.matches(token)) Either.Right(token) else Either.Left(LoginError.RESPONSE)
    } catch (_: SerializationException) {
        Either.Left(LoginError.RESPONSE)
    }

    suspend fun expired(host: String, token: String): Boolean =
        post(host, token, "validateToken") == UNAUTHORIZED

    suspend fun logout(host: String, token: String) {
        post(host, token, "logout")
    }

    private suspend fun post(host: String, token: String, path: String): Int? = withContext(Dispatchers.IO) {
        val server = loginHost(host) ?: return@withContext null
        if (!TOKEN.matches(token)) return@withContext null
        val request = request(server, path)
            .header("Authorization", "Bearer $token")
            .post(ByteArray(0).toRequestBody())
            .build()
        try {
            client.newCall(request).execute().use { it.code }
        } catch (_: IOException) {
            null
        }
    }

    private fun request(host: String, path: String) = Request.Builder()
        .url("$host/api/auth/$path")
        .header("User-Agent", "PoolNoodle TV (Android TV)")
}
