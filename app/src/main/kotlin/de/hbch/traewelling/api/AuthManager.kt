package de.hbch.traewelling.api

import android.content.Context
import androidx.annotation.AnyThread
import com.auth0.android.jwt.JWT
import de.hbch.traewelling.BuildConfig
import de.hbch.traewelling.data.repositories.SecretsRepository
import de.hbch.traewelling.shared.SharedValues
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.openid.appauth.AuthState
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationService
import net.openid.appauth.GrantTypeValues
import net.openid.appauth.TokenRequest
import org.json.JSONException
import java.time.Duration
import java.time.Instant
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

val STATE_LOCK = ReentrantLock()

class AuthManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val secretsRepository = SecretsRepository(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val authService = AuthorizationService(appContext)

    @Volatile
    private var authState: AuthState = AuthState()

    val token get() = authState.accessToken

    init {
        scope.launch {
            secretsRepository.secretsFlow().collect { secrets ->
                val loadedState = if (secrets.authState.isBlank()) {
                    AuthState()
                } else {
                    try {
                        AuthState.jsonDeserialize(secrets.authState)
                    } catch (_: JSONException) {
                        AuthState()
                    }
                }
                val accessToken = loadedState.accessToken
                if (secrets.jwt.isBlank() && !accessToken.isNullOrBlank()) {
                    secretsRepository.updateAuthState(
                        secrets.authState,
                        accessToken,
                        loadedState.refreshToken.orEmpty()
                    )
                }

                STATE_LOCK.withLock {
                    authState = loadedState
                }
            }
        }
    }

    private fun writeState(state: AuthState?) {
        val newState = state ?: AuthState()
        val stateString = state?.jsonSerializeString().orEmpty()
        STATE_LOCK.withLock {
            authState = newState
        }
        scope.launch {
            secretsRepository.updateAuthState(
                stateString,
                newState.accessToken.orEmpty(),
                newState.refreshToken.orEmpty()
            )
        }
    }

    suspend fun hasAuthState(): Boolean =
        secretsRepository.secretsFlow().first().authState.isNotBlank()

    fun replace(state: AuthState?) = writeState(state)

    fun logout() = replace(null)

    private val refreshLock = ReentrantLock()
    private var refreshInFlight = false
    private val waiters = mutableListOf<Pair<(String?) -> Unit, (AuthorizationException?) -> Unit>>()

    @AnyThread
    fun getFreshAccessToken(
        callback: (String?) -> Unit,
        onError: (AuthorizationException?) -> Unit = {}
    ) {
        // Check if token is fresh
        val tokenNow = STATE_LOCK.withLock { authState.accessToken }
        if (isTokenFresh(tokenNow)) {
            callback(tokenNow)
            return
        }

        // start refresh or get informed when refresh is done
        refreshLock.withLock {
            // check token again (avoid race conditions)
            val tokenAgain = STATE_LOCK.withLock { authState.accessToken }
            if (isTokenFresh(tokenAgain)) {
                callback(tokenAgain)
                return
            }

            if (refreshInFlight) {
                waiters += callback to onError
                return
            } else {
                refreshInFlight = true
                waiters += callback to onError
            }
        }

        // only a single refresh can occur
        val currentState = STATE_LOCK.withLock { authState }
        val request = TokenRequest.Builder(
            SharedValues.AUTH_SERVICE_CONFIG,
            BuildConfig.OAUTH_CLIENT_ID
        )
            .setRefreshToken(currentState.refreshToken)
            .setGrantType(GrantTypeValues.REFRESH_TOKEN)
            .build()

        authService.performTokenRequest(request) { tokenResponse, ex ->
            // Update state and get waiters to notify
            val callbacksToNotify: List<Pair<(String?) -> Unit, (AuthorizationException?) -> Unit>> =
                refreshLock.withLock {
                    currentState.update(tokenResponse, ex)
                    writeState(currentState)

                    refreshInFlight = false
                    val copy = waiters.toList()
                    waiters.clear()
                    copy
                }

            // Notify waiters
            if (ex != null) {
                callbacksToNotify.forEach { [_, err] -> err(ex) }
            } else {
                val newToken = tokenResponse?.accessToken
                callbacksToNotify.forEach { [cb, _] -> cb(newToken) }
            }
        }
    }

    private fun isTokenFresh(token: String?): Boolean {
        return !token.isNullOrBlank() && try {
            val jwt = JWT(token)
            val exp = jwt.expiresAt?.toInstant() ?: return false
            Duration.between(Instant.now(), exp) > Duration.ofMinutes(30)
        } catch (_: Exception) {
            false
        }
    }


    companion object {
        @Volatile
        private var INSTANCE: AuthManager? = null

        fun getInstance(context: Context): AuthManager =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: AuthManager(context).also { INSTANCE = it }
            }
    }
}
