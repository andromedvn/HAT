package andromedvn.heuristic.activity.tracker.domain

import andromedvn.heuristic.activity.tracker.data.AcknowledgedGhost
import andromedvn.heuristic.activity.tracker.data.CombinedPreferences
import andromedvn.heuristic.activity.tracker.data.IgnoredSession
import andromedvn.heuristic.activity.tracker.data.SortType
import andromedvn.heuristic.activity.tracker.data.UserSettings
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LegacySettingsCompatibilityTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun `obsolete scheduled vault settings decode but are not re-emitted`() {
        val decoded = json.decodeFromString<UserSettings>(
            """{"sortType":"DURATION","autoBackupUri":"content://old-vault","autoBackupIntervalHours":6}"""
        )

        assertEquals(SortType.DURATION, decoded.sortType)
        val encoded = json.encodeToString(decoded)
        assertFalse(encoded.contains("autoBackupUri"))
        assertFalse(encoded.contains("autoBackupIntervalHours"))
    }

    @Test
    fun `legacy suppression records still round trip`() {
        val original = CombinedPreferences(
            settings = UserSettings(),
            hiddenApps = setOf("com.hidden"),
            ignoredSessions = listOf(IgnoredSession("com.app", 10L, 20L)),
            acknowledgedGhosts = listOf(AcknowledgedGhost("com.app", 30L, 40L))
        )

        val decoded = json.decodeFromString<CombinedPreferences>(json.encodeToString(original))
        assertEquals(original, decoded)
    }
}
