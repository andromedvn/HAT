package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartBucketFractionTest {
    @Test
    fun `a full spring forward day fills its chart bar`() {
        val start = 1_000_000L
        val end = start + 23L * 3_600_000L
        assertEquals(1f, chartBucketFraction(end - start, start, end), 0.0001f)
    }

    @Test
    fun `a full fall back day fills its chart bar without clamping away the extra hour`() {
        val start = 1_000_000L
        val end = start + 25L * 3_600_000L
        assertEquals(1f, chartBucketFraction(end - start, start, end), 0.0001f)
    }

    @Test
    fun `partial and invalid buckets keep their defined fractions`() {
        assertEquals(0.5f, chartBucketFraction(30_000L, 0L, 60_000L), 0.0001f)
        assertEquals(0f, chartBucketFraction(30_000L, 60_000L, 60_000L), 0.0001f)
        assertEquals(1f, chartBucketFraction(90_000L, 0L, 60_000L), 0.0001f)
    }
}
