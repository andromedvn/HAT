package andromedvn.heuristic.activity.tracker.domain

import andromedvn.heuristic.activity.tracker.data.SortType
import andromedvn.heuristic.activity.tracker.data.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardSortContractTest {
    @Test
    fun `new installs default to longest first`() {
        assertEquals(SortType.DURATION, UserSettings().sortType)
    }

    @Test
    fun `dashboard selector uses plain labels in the chosen order`() {
        assertEquals(
            listOf(SortType.DURATION, SortType.RECENT, SortType.CHRONOLOGICAL),
            SortType.dashboardOrder
        )
        assertEquals(
            listOf("Longest", "Newest", "Earliest"),
            SortType.dashboardOrder.map { it.dashboardLabel }
        )
    }
}
