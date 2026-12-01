package andromedvn.heuristic.activity.tracker.domain

import andromedvn.heuristic.activity.tracker.data.AppUsageItem
import andromedvn.heuristic.activity.tracker.data.OfflineActivityItem
import andromedvn.heuristic.activity.tracker.data.ScreenOffItem
import andromedvn.heuristic.activity.tracker.data.detailsRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionCardDestinationTest {
    @Test
    fun `app session opens its app details`() {
        val item = AppUsageItem("com.example.app", "Example", 1000L, 1L)
        assertEquals(NavRouteCodec.appDetailsRoute(item.packageName), item.detailsRoute())
    }

    @Test
    fun `labeled activity opens its offline details`() {
        val item = OfflineActivityItem("Sleep", "Sleep", 1000L, 1L, "Sleep")
        assertEquals(NavRouteCodec.offlineDetailsRoute(item.id), item.detailsRoute())
    }

    @Test
    fun `screen off evidence opens label gaps instead of a dead tap`() {
        val item = ScreenOffItem("com.example.app", "Example", 1000L, 1L)
        assertEquals("label_gaps", item.detailsRoute())
    }
}
