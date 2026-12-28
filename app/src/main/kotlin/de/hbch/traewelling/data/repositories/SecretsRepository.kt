package de.hbch.traewelling.data.repositories

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import com.google.crypto.tink.integration.android.AndroidKeystore
import de.hbch.traewelling.data.models.Secrets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import java.security.KeyStore

fun getAead(): Aead {
    val alias = "secrets"
    val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    if (!ks.containsAlias(alias)) {
        AndroidKeystore.generateNewAes256GcmKey(alias)
    }
    return AndroidKeystore.getAead(alias)
}

val Context.secretsDataStore: DataStore<Secrets> by dataStore(
    fileName = "secrets.json",
    serializer = AeadSerializer(
        aead = getAead(),
        wrappedSerializer = Secrets.SecretsSerializer,
    ),
    corruptionHandler = ReplaceFileCorruptionHandler { Secrets() },
    produceMigrations = { context -> listOf(SecretsSecureStorageMigration(context)) },
    scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
)

class SecretsRepository(context: Context) {
    private val dataStore = context.applicationContext.secretsDataStore

    fun secretsFlow(): Flow<Secrets> = dataStore.data

    suspend fun updateAuthState(authState: String, jwt: String, refreshToken: String) {
        dataStore.updateData { secrets ->
            secrets.copy(
                authState = authState,
                jwt = jwt,
                refreshToken = refreshToken,
            )
        }
    }

    suspend fun updateUpEndpoint(endpoint: String) {
        dataStore.updateData { secrets ->
            secrets.copy(upEndpoint = endpoint)
        }
    }

    suspend fun updateTravelynxToken(token: String) {
        dataStore.updateData { secrets ->
            secrets.copy(travelynxToken = token)
        }
    }

    suspend fun updateWebhookRegistration(webhookUserId: String, webhookId: Int) {
        dataStore.updateData { secrets ->
            secrets.copy(
                webhookUserId = webhookUserId,
                trwlWebhookId = webhookId,
            )
        }
    }

    suspend fun resetApplication() {
        dataStore.updateData { secrets ->
            secrets.copy(
                jwt = "",
                refreshToken = "",
                travelynxToken = "",
                upEndpoint = "",
                webhookUserId = "",
                trwlWebhookId = 0,
            )
        }
    }
}
