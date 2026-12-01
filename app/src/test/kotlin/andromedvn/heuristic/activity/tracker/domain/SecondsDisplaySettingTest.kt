package andromedvn.heuristic.activity.tracker.domain

import andromedvn.heuristic.activity.tracker.data.UserSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecondsDisplaySettingTest {
    private val json = Json

    @Test
    fun `old settings default seconds off`() {
        val decoded = json.decodeFromString(UserSettings.serializer(), "{\"themeType\":\"STATIC\"}")
        assertFalse(decoded.showSecondsInSummaries)
    }

    @Test
    fun `seconds preference round trips through vault settings json`() {
        val encoded = json.encodeToString(UserSettings.serializer(), UserSettings(showSecondsInSummaries = true))
        val decoded = json.decodeFromString(UserSettings.serializer(), encoded)
        assertTrue(decoded.showSecondsInSummaries)
    }
}
