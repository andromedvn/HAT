package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SessionCardInteractionContractTest {
    private val source = File(
        "src/main/kotlin/andromedvn/heuristic/activity/tracker/ui/screens/ActivityDetailsScreen.kt"
    ).readText()

    @Test
    fun `normal tap opens detailed session information`() {
        assertTrue(source.contains("var sessionDetails by remember { mutableStateOf<SessionItem?>(null) }"))
        assertTrue(source.contains("sessionDetails = session"))
        assertTrue(source.contains("sessionDetails?.let { session ->"))
        assertTrue(source.contains("TimeUtils.formatTimeSecs(session.startTime)"))
        assertTrue(source.contains("TimeUtils.formatTimeSecs(session.endTime)"))
        assertTrue(source.contains("TimeUtils.formatDurationDetailed(session.displayedDuration)"))
    }

    @Test
    fun `top right actions move into bottom text action bars`() {
        assertFalse(source.contains("Icons.Default.VisibilityOff"))
        assertFalse(source.contains("Icons.Default.Edit"))
        assertFalse(source.contains("Icons.Default.Delete"))
        assertTrue(source.contains("Text(\"Hide App\""))
        assertTrue(source.contains("Text(\"Convert\""))
        assertTrue(source.contains("Text(\"Edit Label\""))
        assertTrue(source.contains("Text(\"Delete\""))
        assertEquals(2, Regex("BatchSelectionBar\\(").findAll(source).count())
    }

    @Test
    fun `back closes session details and activity actions before leaving`() {
        assertTrue(source.contains("else if (sessionDetails != null) { sessionDetails = null }"))
        assertTrue(source.contains("else if (showActivityActions) { showActivityActions = false }"))
    }
}
