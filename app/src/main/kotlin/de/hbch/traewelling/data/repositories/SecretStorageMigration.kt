package de.hbch.traewelling.data.repositories

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.jcloquell.androidsecurestorage.SecureStorage
import de.hbch.traewelling.BuildConfig
import de.hbch.traewelling.data.models.Secrets
import de.hbch.traewelling.shared.SharedValues
import de.hbch.traewelling.ui.composables.OpenRailwayMapLayer
import de.hbch.traewelling.widget.models.WidgetStationsState
import kotlinx.serialization.json.Json
import net.openid.appauth.AuthState
import net.openid.appauth.GrantTypeValues
import net.openid.appauth.TokenRequest
import net.openid.appauth.TokenResponse

private class LegacySecureStorage(context: Context) {
    private val storage = SecureStorage(context)

    val authState: String? by lazy {
        storage.getObject(SharedValues.SS_AUTH_STATE, String::class.java)
    }
    val jwt: String? by lazy { storage.getObject(SharedValues.SS_JWT, String::class.java) }
    val refreshToken: String? by lazy {
        storage.getObject(SharedValues.SS_REFRESH_TOKEN, String::class.java)
    }
    val hashtag: String? by lazy { storage.getObject(SharedValues.SS_HASHTAG, String::class.java) }
    val travelynxToken: String? by lazy {
        storage.getObject(SharedValues.SS_TRAVELYNX_TOKEN, String::class.java)
    }
    val travelynxAutoCheckin: Boolean? by lazy {
        storage.getObject(SharedValues.SS_TRAVELYNX_AUTO_CHECKIN, Boolean::class.java)
    }
    val trwlAutoLogin: Boolean? by lazy {
        storage.getObject(SharedValues.SS_TRWL_AUTO_LOGIN, Boolean::class.java)
    }
    val ormLayer: OpenRailwayMapLayer? by lazy {
        storage.getObject(SharedValues.SS_ORM_LAYER, OpenRailwayMapLayer::class.java)
    }
    val upEndpoint: String? by lazy {
        storage.getObject(SharedValues.SS_UP_ENDPOINT, String::class.java)
    }
    val webhookUserId: String? by lazy {
        storage.getObject(SharedValues.SS_WEBHOOK_USER_ID, String::class.java)
    }
    val trwlWebhookId: Int? by lazy {
        storage.getObject(SharedValues.SS_TRWL_WEBHOOK_ID, Int::class.java)
    }
    val checkInCount: Long? by lazy {
        storage.getObject(SharedValues.SS_CHECK_IN_COUNT, Long::class.java)
    }
    val displayTagsInCard: Boolean? by lazy {
        storage.getObject(SharedValues.SS_DISPLAY_TAGS_IN_CARD, Boolean::class.java)
    }
    val displayJourneyNumber: Boolean? by lazy {
        storage.getObject(SharedValues.SS_DISPLAY_JOURNEY_NUMBER, Boolean::class.java)
    }
    val displayDivergentStop: Boolean? by lazy {
        storage.getObject(SharedValues.SS_DISPLAY_DIVERGENT_STOP, Boolean::class.java)
    }
    val useSystemFont: Boolean? by lazy {
        storage.getObject(SharedValues.SS_USE_SYSTEM_FONT, Boolean::class.java)
    }
    val notificationsEnabled: Boolean? by lazy {
        storage.getObject(SharedValues.SS_NOTIFICATIONS_ENABLED, Boolean::class.java)
    }
    val customTagsEnabled: Boolean? by lazy {
        storage.getObject(SharedValues.SS_CUSTOM_TAGS_ENABLED, Boolean::class.java)
    }
    val widgetStationsState: WidgetStationsState? by lazy {
        storage.getObject(SharedValues.SS_WIDGET_STATIONS_STATE, String::class.java)
            ?.let { Json.decodeFromString<WidgetStationsState>(it) }
    }

    fun remove(vararg keys: String) {
        keys.forEach(storage::removeObject)
    }
}

internal class AppPreferencesSecureStorageMigration(
    context: Context,
) : DataMigration<Preferences> {
    private val legacy = LegacySecureStorage(context)

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        legacy.hasAppPreferences()

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply {
            if (HASHTAG !in this) legacy.hashtag?.let { this[HASHTAG] = it }
            if (TRAVELYNX_AUTO_CHECKIN !in this) {
                legacy.travelynxAutoCheckin?.let { this[TRAVELYNX_AUTO_CHECKIN] = it }
            }
            if (TRWL_AUTO_LOGIN !in this) {
                legacy.trwlAutoLogin?.let { this[TRWL_AUTO_LOGIN] = it }
            }
            if (ORM_LAYER !in this) legacy.ormLayer?.let { this[ORM_LAYER] = it.name }
            if (DISPLAY_TAGS_IN_CARD !in this) {
                legacy.displayTagsInCard?.let { this[DISPLAY_TAGS_IN_CARD] = it }
            }
            if (DISPLAY_JOURNEY_NUMBER !in this) {
                legacy.displayJourneyNumber?.let { this[DISPLAY_JOURNEY_NUMBER] = it }
            }
            if (DISPLAY_DIVERGENT_STOP !in this) {
                legacy.displayDivergentStop?.let { this[DISPLAY_DIVERGENT_STOP] = it }
            }
            if (USE_SYSTEM_FONT !in this) {
                legacy.useSystemFont?.let { this[USE_SYSTEM_FONT] = it }
            }
            if (CUSTOM_TAGS_ENABLED !in this) {
                legacy.customTagsEnabled?.let { this[CUSTOM_TAGS_ENABLED] = it }
            }
        }

    override suspend fun cleanUp() {
        legacy.remove(
            SharedValues.SS_HASHTAG,
            SharedValues.SS_TRAVELYNX_AUTO_CHECKIN,
            SharedValues.SS_TRWL_AUTO_LOGIN,
            SharedValues.SS_ORM_LAYER,
            SharedValues.SS_NOTIFICATIONS_ENABLED,
            SharedValues.SS_DISPLAY_TAGS_IN_CARD,
            SharedValues.SS_DISPLAY_JOURNEY_NUMBER,
            SharedValues.SS_DISPLAY_DIVERGENT_STOP,
            SharedValues.SS_USE_SYSTEM_FONT,
            SharedValues.SS_CUSTOM_TAGS_ENABLED,
        )
    }

}

internal class AppStateSecureStorageMigration(
    context: Context,
) : DataMigration<Preferences> {
    private val legacy = LegacySecureStorage(context)

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        legacy.checkInCount != null || legacy.widgetStationsState != null

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply {
            if (CHECK_IN_COUNT !in this) {
                legacy.checkInCount?.let {
                    this[CHECK_IN_COUNT] = it.coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
                }
            }
            if (WIDGET_STATION_STATE !in this) {
                legacy.widgetStationsState?.let {
                    this[WIDGET_STATION_STATE] = Json.encodeToString(it)
                }
            }
        }

    override suspend fun cleanUp() {
        legacy.remove(
            SharedValues.SS_CHECK_IN_COUNT,
            SharedValues.SS_WIDGET_STATIONS_STATE,
        )
    }
}

internal class SecretsSecureStorageMigration(
    context: Context,
) : DataMigration<Secrets> {
    private val legacy = LegacySecureStorage(context)

    override suspend fun shouldMigrate(
        currentData: Secrets,
    ): Boolean =
        legacy.authState != null ||
                legacy.jwt != null ||
                legacy.refreshToken != null ||
                legacy.travelynxToken != null ||
                legacy.upEndpoint != null ||
                legacy.webhookUserId != null ||
                legacy.trwlWebhookId != null

    override suspend fun migrate(
        currentData: Secrets,
    ): Secrets {
        val migratedAuthState = legacy.authState?.takeIf(String::isNotBlank)
            ?: createAuthState(
                legacy.jwt ?: currentData.jwt,
                legacy.refreshToken ?: currentData.refreshToken,
            )
        return currentData.copy(
            authState = currentData.authState.ifBlank { migratedAuthState.orEmpty() },
            jwt = currentData.jwt.ifBlank { legacy.jwt.orEmpty() },
            refreshToken = currentData.refreshToken.ifBlank { legacy.refreshToken.orEmpty() },
            travelynxToken = currentData.travelynxToken.ifBlank { legacy.travelynxToken.orEmpty() },
            upEndpoint = currentData.upEndpoint.ifBlank { legacy.upEndpoint.orEmpty() },
            webhookUserId = currentData.webhookUserId.ifBlank { legacy.webhookUserId.orEmpty() },
            trwlWebhookId = currentData.trwlWebhookId.takeIf { it != 0 }
                ?: (legacy.trwlWebhookId ?: 0),
        )
    }

    override suspend fun cleanUp() {
        legacy.remove(
            SharedValues.SS_AUTH_STATE,
            SharedValues.SS_JWT,
            SharedValues.SS_REFRESH_TOKEN,
            SharedValues.SS_TRAVELYNX_TOKEN,
            SharedValues.SS_UP_ENDPOINT,
            SharedValues.SS_WEBHOOK_USER_ID,
            SharedValues.SS_TRWL_WEBHOOK_ID,
        )
    }

    private fun createAuthState(jwt: String?, refreshToken: String?): String? {
        if (jwt == null || refreshToken == null) return null

        val authState = AuthState(SharedValues.AUTH_SERVICE_CONFIG)
        val request = TokenRequest.Builder(
            SharedValues.AUTH_SERVICE_CONFIG,
            BuildConfig.OAUTH_CLIENT_ID,
        )
            .setGrantType(GrantTypeValues.REFRESH_TOKEN)
            .setRefreshToken(refreshToken)
            .build()
        val response = TokenResponse.Builder(request)
            .setAccessToken(jwt)
            .setRefreshToken(refreshToken)
            .build()
        authState.update(response, null)
        return authState.jsonSerializeString()
    }
}

private fun LegacySecureStorage.hasAppPreferences(): Boolean =
    hashtag != null ||
            travelynxAutoCheckin != null ||
            trwlAutoLogin != null ||
            ormLayer != null ||
            notificationsEnabled != null ||
            displayTagsInCard != null ||
            displayJourneyNumber != null ||
            displayDivergentStop != null ||
            useSystemFont != null ||
            customTagsEnabled != null
