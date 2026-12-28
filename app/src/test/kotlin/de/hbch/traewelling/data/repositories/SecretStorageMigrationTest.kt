package de.hbch.traewelling.data.repositories

import androidx.datastore.preferences.core.emptyPreferences
import de.hbch.traewelling.data.models.Secrets
import de.hbch.traewelling.shared.SharedValues
import de.hbch.traewelling.ui.composables.OpenRailwayMapLayer
import de.hbch.traewelling.widget.models.WidgetStation
import de.hbch.traewelling.widget.models.WidgetStationsState
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import net.openid.appauth.AuthState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SecretStorageMigrationTest {
    @Test
    fun appPreferencesMigrationCopiesLegacyValuesAndKeepsCurrentValues() = runBlocking {
        val legacy = FakeLegacySecureStorage().apply {
            hashtag = "#legacy"
            travelynxAutoCheckin = true
            trwlAutoLogin = false
            ormLayer = OpenRailwayMapLayer.SIGNALS
            displayTagsInCard = false
            displayJourneyNumber = false
            displayDivergentStop = false
            useSystemFont = true
            customTagsEnabled = true
        }
        val migration = AppPreferencesSecureStorageMigration(legacy)
        val current = emptyPreferences().toMutablePreferences().apply {
            this[HASHTAG] = "#current"
            this[TRWL_AUTO_LOGIN] = true
        }

        assertTrue(migration.shouldMigrate(current))
        val migrated = migration.migrate(current)

        assertEquals("#current", migrated[HASHTAG])
        assertEquals(true, migrated[TRAVELYNX_AUTO_CHECKIN])
        assertEquals(true, migrated[TRWL_AUTO_LOGIN])
        assertEquals(OpenRailwayMapLayer.SIGNALS.name, migrated[ORM_LAYER])
        assertEquals(false, migrated[DISPLAY_TAGS_IN_CARD])
        assertEquals(false, migrated[DISPLAY_JOURNEY_NUMBER])
        assertEquals(false, migrated[DISPLAY_DIVERGENT_STOP])
        assertEquals(true, migrated[USE_SYSTEM_FONT])
        assertEquals(true, migrated[CUSTOM_TAGS_ENABLED])

        migration.cleanUp()
        assertEquals(
            setOf(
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
            ),
            legacy.removedKeys,
        )
    }

    @Test
    fun appPreferencesMigrationSkipsWhenNoLegacyPreferencesExist() = runBlocking {
        val migration = AppPreferencesSecureStorageMigration(FakeLegacySecureStorage())

        assertFalse(migration.shouldMigrate(emptyPreferences()))
    }

    @Test
    fun appStateMigrationClampsCountAndCopiesWidgetState() = runBlocking {
        val stations = WidgetStationsState(listOf(WidgetStation(42, "Central", "train")))
        val legacy = FakeLegacySecureStorage().apply {
            checkInCount = Int.MAX_VALUE.toLong() + 1
            widgetStationsState = stations
        }
        val migration = AppStateSecureStorageMigration(legacy)
        val current = emptyPreferences()

        assertTrue(migration.shouldMigrate(current))
        val migrated = migration.migrate(current)

        assertEquals(Int.MAX_VALUE, migrated[CHECK_IN_COUNT])
        assertEquals(stations, Json.decodeFromString<WidgetStationsState>(migrated[WIDGET_STATION_STATE]!!))
    }

    @Test
    fun appStateMigrationKeepsExistingValuesAndHandlesNegativeCount() = runBlocking {
        val legacy = FakeLegacySecureStorage().apply { checkInCount = -10 }
        val migration = AppStateSecureStorageMigration(legacy)
        val current = emptyPreferences().toMutablePreferences().apply {
            this[CHECK_IN_COUNT] = 17
            this[WIDGET_STATION_STATE] = """{"stations":[]}"""
        }

        val migrated = migration.migrate(current)

        assertEquals(17, migrated[CHECK_IN_COUNT])
        assertEquals("""{"stations":[]}""", migrated[WIDGET_STATION_STATE])
    }

    @Test
    fun secretsMigrationCopiesLegacyValuesAndKeepsCurrentValues() = runBlocking {
        val legacy = FakeLegacySecureStorage().apply {
            authState = "legacy-auth-state"
            jwt = "legacy-jwt"
            refreshToken = "legacy-refresh"
            travelynxToken = "legacy-travelynx"
            upEndpoint = "legacy-endpoint"
            webhookUserId = "legacy-user"
            trwlWebhookId = 29
        }
        val migration = SecretsSecureStorageMigration(legacy)
        val current = Secrets(
            jwt = "current-jwt",
            travelynxToken = "current-travelynx",
            webhookUserId = "current-user",
            trwlWebhookId = 7,
        )

        assertTrue(migration.shouldMigrate(current))
        val migrated = migration.migrate(current)

        assertEquals("legacy-auth-state", migrated.authState)
        assertEquals("current-jwt", migrated.jwt)
        assertEquals("legacy-refresh", migrated.refreshToken)
        assertEquals("current-travelynx", migrated.travelynxToken)
        assertEquals("legacy-endpoint", migrated.upEndpoint)
        assertEquals("current-user", migrated.webhookUserId)
        assertEquals(7, migrated.trwlWebhookId)

        migration.cleanUp()
        assertEquals(
            setOf(
                SharedValues.SS_AUTH_STATE,
                SharedValues.SS_JWT,
                SharedValues.SS_REFRESH_TOKEN,
                SharedValues.SS_TRAVELYNX_TOKEN,
                SharedValues.SS_UP_ENDPOINT,
                SharedValues.SS_WEBHOOK_USER_ID,
                SharedValues.SS_TRWL_WEBHOOK_ID,
            ),
            legacy.removedKeys,
        )
    }

    @Test
    fun secretsMigrationBuildsAuthStateFromTokensWhenNoLegacyStateExists() = runBlocking {
        val legacy = FakeLegacySecureStorage().apply {
            jwt = "legacy-jwt"
            refreshToken = "legacy-refresh"
        }

        val migrated = SecretsSecureStorageMigration(legacy).migrate(Secrets())
        val authState = AuthState.jsonDeserialize(migrated.authState)

        assertEquals("legacy-jwt", authState.accessToken)
        assertEquals("legacy-refresh", authState.refreshToken)
    }

    @Test
    fun secretsMigrationSkipsWhenNoLegacySecretsExist() = runBlocking {
        val migration = SecretsSecureStorageMigration(FakeLegacySecureStorage())

        assertFalse(migration.shouldMigrate(Secrets()))
    }
}

private class FakeLegacySecureStorage : LegacySecureStorage {
    override var authState: String? = null
    override var jwt: String? = null
    override var refreshToken: String? = null
    override var hashtag: String? = null
    override var travelynxToken: String? = null
    override var travelynxAutoCheckin: Boolean? = null
    override var trwlAutoLogin: Boolean? = null
    override var ormLayer: OpenRailwayMapLayer? = null
    override var upEndpoint: String? = null
    override var webhookUserId: String? = null
    override var trwlWebhookId: Int? = null
    override var checkInCount: Long? = null
    override var displayTagsInCard: Boolean? = null
    override var displayJourneyNumber: Boolean? = null
    override var displayDivergentStop: Boolean? = null
    override var useSystemFont: Boolean? = null
    override var notificationsEnabled: Boolean? = null
    override var customTagsEnabled: Boolean? = null
    override var widgetStationsState: WidgetStationsState? = null
    val removedKeys = mutableSetOf<String>()

    override fun remove(vararg keys: String) {
        removedKeys += keys
    }
}
