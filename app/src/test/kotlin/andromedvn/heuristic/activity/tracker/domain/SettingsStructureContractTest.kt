package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsStructureContractTest {
    private val source = File(
        "src/main/kotlin/andromedvn/heuristic/activity/tracker/ui/screens/SettingsScreen.kt"
    ).readText()

    @Test
    fun `show seconds description stays short and plain`() {
        assertTrue(source.contains("subtitle = \"Show seconds everywhere there is time\""))
    }

    @Test
    fun `appearance owns display controls before data and tracking`() {
        val appearance = source.indexOf("Text(\"APPEARANCE\"")
        val showSeconds = source.indexOf("title = \"Show seconds\"")
        val cardOrder = source.indexOf("HatSlidingSelector<SortType>(\"Dashboard Card Order\"")
        val data = source.indexOf("Text(\"DATA CONTROL\"")
        val tracking = source.indexOf("Text(\"TRACKING\"")

        assertTrue("Appearance section is missing", appearance >= 0)
        assertTrue("Data section is missing", data > appearance)
        assertTrue("Tracking section is missing", tracking > data)
        assertTrue("Show seconds belongs in Appearance", showSeconds in (appearance + 1) until data)
        assertTrue("Dashboard Card Order belongs in Appearance", cardOrder in (appearance + 1) until data)
        assertTrue(source.contains("SortType.dashboardOrder.map { it.dashboardLabel to it }"))
    }
}
