package de.hbch.traewelling.data.models

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

@Serializable
data class Secrets(
    val jwt: String = "",
    val refreshToken: String = "",
    val authState: String = "",
    val travelynxToken: String = "",
    val upEndpoint: String = "",
    val webhookUserId: Int = 0,
    val trwlWebhookId: Int = 0,
) {
    object SecretsSerializer : Serializer<Secrets> {
        override val defaultValue = Secrets()

        override suspend fun readFrom(input: InputStream): Secrets =
            try {
                Json.decodeFromString(Secrets.serializer(), input.readBytes().decodeToString())
            } catch (serialization: SerializationException) {
                throw CorruptionException("Unable to read Secrets", serialization)
            }

        override suspend fun writeTo(t: Secrets, output: OutputStream) {
            withContext(Dispatchers.IO) {
                output.write(Json.encodeToString(serializer(), t).encodeToByteArray())
            }
        }
    }
}
