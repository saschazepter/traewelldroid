package de.hbch.traewelling.data.repositories

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import androidx.datastore.tink.AeadSerializer
import com.google.crypto.tink.Aead
import de.hbch.traewelling.data.models.Secrets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow

fun provideAead(): Aead {
    TODO()
}

val Context.secretsDataStore: DataStore<Secrets> by dataStore(
    fileName = "secrets.json",
    serializer = AeadSerializer<Secrets>(
        aead = provideAead(),
        wrappedSerializer = Secrets.SecretsSerializer,
    ),
    scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
)

class SecretsRepository(private val context: Context) {
    fun secretsFlow(): Flow<Secrets> = context.secretsDataStore.data
}
