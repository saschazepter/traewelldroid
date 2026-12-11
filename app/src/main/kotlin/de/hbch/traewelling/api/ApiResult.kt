package de.hbch.traewelling.api

import de.hbch.traewelling.api.models.Data
import de.hbch.traewelling.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class HttpError(val code: Int, val errorBody: String? = null) : ApiResult<Nothing>
    data class NetworkError(val throwable: Throwable) : ApiResult<Nothing>

    fun getOrNull(): T? = (this as? Success)?.data
    val isSuccess: Boolean get() = this is Success

    fun errorOrNull(): ApiError? = when (this) {
        is Success -> null
        is HttpError -> ApiError.fromHttpError(code, errorBody)
        is NetworkError -> ApiError.fromThrowable(throwable)
    }
}

suspend inline fun <T> safeApiCall(
    logError: Boolean = true,
    reportError: Boolean = true,
    crossinline block: suspend () -> Response<T>,
): ApiResult<T> {
    val result = try {
        val response = block()
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                ApiResult.Success(body)
            } else {
                ApiResult.HttpError(response.code(), "Empty response body")
            }
        } else {
            val errorBody = withContext(Dispatchers.IO) {
                response.errorBody()?.string()
            }
            ApiResult.HttpError(response.code(), errorBody)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        if (logError) {
            Logger.captureException(t)
        }
        ApiResult.NetworkError(t)
    }
    if (reportError) {
        result.errorOrNull()?.let(ApiErrorReporter::report)
    }
    return result
}

suspend inline fun <T> safeDataApiCall(
    logError: Boolean = true,
    reportError: Boolean = true,
    crossinline block: suspend () -> Response<Data<T>>,
): ApiResult<T> {
    return when (val result = safeApiCall(logError = logError, reportError = reportError, block = block)) {
        is ApiResult.Success -> ApiResult.Success(result.data.data)
        is ApiResult.HttpError -> result
        is ApiResult.NetworkError -> result
    }
}

suspend inline fun safeUnitApiCall(
    logError: Boolean = true,
    reportError: Boolean = true,
    crossinline block: suspend () -> Response<Unit>,
): ApiResult<Unit> {
    val result = try {
        val response = block()
        if (response.isSuccessful) {
            ApiResult.Success(Unit)
        } else {
            val errorBody = withContext(Dispatchers.IO) {
                response.errorBody()?.string()
            }
            ApiResult.HttpError(response.code(), errorBody)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        if (logError) {
            Logger.captureException(t)
        }
        ApiResult.NetworkError(t)
    }
    if (reportError) {
        result.errorOrNull()?.let(ApiErrorReporter::report)
    }
    return result
}
