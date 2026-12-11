package de.hbch.traewelling.api

import androidx.annotation.StringRes
import com.google.gson.JsonParser
import de.hbch.traewelling.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

enum class ApiErrorType(@param:StringRes val messageResId: Int) {
    NO_INTERNET(R.string.error_no_internet),
    TIMEOUT(R.string.error_timeout),
    SSL_ERROR(R.string.error_ssl),
    SERVER_ERROR(R.string.error_server),
    RATE_LIMITED(R.string.error_rate_limited),
    NOT_FOUND(R.string.error_not_found),
    FORBIDDEN(R.string.error_forbidden),
    CLIENT_ERROR(R.string.error_client),
    UNKNOWN(R.string.error_occurred),
}

data class ApiError(
    val type: ApiErrorType,
    val httpCode: Int? = null,
    val exceptionName: String? = null,
    val message: String? = null,
    val responseBody: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
) {
    val hasDetails: Boolean
        get() = httpCode != null ||
            !exceptionName.isNullOrBlank() ||
            !message.isNullOrBlank() ||
            !responseBody.isNullOrBlank()

    companion object {
        private const val MAX_BODY_LENGTH = 1000

        fun fromHttpError(code: Int, errorBody: String?): ApiError {
            val type = when {
                code == 403 -> ApiErrorType.FORBIDDEN
                code == 404 -> ApiErrorType.NOT_FOUND
                code == 429 -> ApiErrorType.RATE_LIMITED
                code in 400..499 -> ApiErrorType.CLIENT_ERROR
                code in 500..599 -> ApiErrorType.SERVER_ERROR
                else -> ApiErrorType.UNKNOWN
            }
            val trimmedBody = errorBody?.trim()?.takeIf { it.isNotEmpty() }
            val extractedMessage = trimmedBody?.let(::extractJsonMessage)
            val displayBody = trimmedBody
                ?.takeIf { it != extractedMessage }
                ?.let { body ->
                    if (body.length > MAX_BODY_LENGTH) {
                        body.take(MAX_BODY_LENGTH) + "…"
                    } else {
                        body
                    }
                }
            return ApiError(
                type = type,
                httpCode = code,
                message = extractedMessage,
                responseBody = displayBody,
            )
        }

        fun fromThrowable(throwable: Throwable): ApiError {
            val causes = generateSequence(throwable) { it.cause }.toList()
            val type = when {
                causes.any {
                    it is UnknownHostException ||
                        it is ConnectException ||
                        it is NoRouteToHostException
                } -> ApiErrorType.NO_INTERNET
                causes.any { it is SocketTimeoutException } -> ApiErrorType.TIMEOUT
                causes.any { it is SSLException } -> ApiErrorType.SSL_ERROR
                else -> ApiErrorType.UNKNOWN
            }
            return ApiError(
                type = type,
                exceptionName = throwable::class.java.simpleName.ifBlank { throwable::class.java.name },
                message = throwable.localizedMessage ?: throwable.message,
            )
        }

        private fun extractJsonMessage(rawBody: String): String? {
            return try {
                val element = JsonParser.parseString(rawBody)
                if (!element.isJsonObject) return null
                val obj = element.asJsonObject
                val message = obj.get("message")
                    ?.takeIf { it.isJsonPrimitive }
                    ?.asString
                    ?.takeIf { it.isNotBlank() }
                message
            } catch (_: Exception) {
                null
            }
        }
    }
}

object ApiErrorReporter {
    private val _currentError = MutableStateFlow<ApiError?>(null)
    val currentError: StateFlow<ApiError?> = _currentError.asStateFlow()

    fun report(error: ApiError) {
        // HTTP 401 is already handled globally by ErrorInterceptor -> UnauthorizedEvent
        if (error.httpCode == 401) return
        _currentError.value = error
    }

    fun dismiss() {
        _currentError.value = null
    }
}
