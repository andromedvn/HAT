package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ChartInteractionContractTest {
    private val charts = File("src/main/kotlin/andromedvn/heuristic/activity/tracker/ui/components/Charts.kt").readText()
    private val details = File("src/main/kotlin/andromedvn/heuristic/activity/tracker/ui/screens/ActivityDetailsScreen.kt").readText()
    private val offline = File("src/main/kotlin/andromedvn/heuristic/activity/tracker/ui/screens/OfflineStatsScreen.kt").readText()
    private val common = File("src/main/kotlin/andromedvn/heuristic/activity/tracker/ui/components/CommonComponents.kt").readText()

    @Test
    fun `single series charts label the bucket without inventing a stack`() {
        assertTrue(charts.contains("singleSeriesLabel: String? = null"))
        assertTrue(charts.contains("val newIdx = -1"))
        assertTrue(details.contains("singleSeriesLabel = if (type == \"app\") \"Apps Usage\" else \"Labeled Activity\""))
        assertTrue(offline.contains("singleSeriesLabel = \"Labeled Activity\""))
    }

    @Test
    fun `labeled normal tap reuses the label editor with gap style details`() {
        assertTrue(details.contains("ActivityEditorDialog("))
        assertTrue(details.contains("LedgerContext.StandardGap(session.startTime, session.endTime)"))
        assertTrue(details.contains("dialogTitle = \"Labeled Activity\""))
        assertTrue(details.contains("ledgerTitle = \"Activity details\""))
        assertTrue(common.contains("dialogTitle: String = \"Label Activity\""))
        assertTrue(common.contains("ledgerTitle: String = \"Gap details\""))
    }

    @Test
    fun `long pressing labeled cards emits offline highlight events`() {
        assertTrue(details.contains("point = pt,"))
        assertTrue(details.contains("stackIndex = -1"))
        assertTrue(details.contains("activeTags = chartSyncTags(s.startTime, s.endTime, dashState.timeRange)"))
        assertTrue(offline.contains("stackIndex = -1"))
        assertTrue(offline.contains("viewModel.setChartHighlight(HighlightEvent("))
        assertTrue(offline.contains("activeTags = item.activeTimeTags"))
    }
}
