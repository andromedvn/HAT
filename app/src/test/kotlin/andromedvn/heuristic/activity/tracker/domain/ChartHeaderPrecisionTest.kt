package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartHeaderPrecisionTest {
    @Test
    fun `detailed value is used when it fits`() {
        val choice = ChartHeaderPrecision.choose(
            compact = "12h 1m",
            detailed = "12h 1m 49s",
            availablePx = 200,
            measure = { if (it.contains("49")) 190 else 100 }
        )

        assertEquals("12h 1m 49s", choice.text)
        assertEquals(ChartHeaderLayout.ROW, choice.layout)
    }

    @Test
    fun `compact value is used when detailed value does not fit`() {
        val choice = ChartHeaderPrecision.choose(
            compact = "12h 1m",
            detailed = "12h 1m 49s",
            availablePx = 150,
            measure = { if (it.contains("49")) 190 else 100 }
        )

        assertEquals("12h 1m", choice.text)
        assertEquals(ChartHeaderLayout.ROW, choice.layout)
    }

    @Test
    fun `header stacks when even compact value does not fit`() {
        val choice = ChartHeaderPrecision.choose(
            compact = "12h 1m",
            detailed = "12h 1m 49s",
            availablePx = 80,
            measure = { if (it.contains("49")) 190 else 100 }
        )

        assertEquals("12h 1m", choice.text)
        assertEquals(ChartHeaderLayout.STACK, choice.layout)
    }

    @Test
    fun `missing detailed value keeps compact value`() {
        val choice = ChartHeaderPrecision.choose(
            compact = "1h",
            detailed = null,
            availablePx = 150,
            measure = { 100 }
        )

        assertEquals("1h", choice.text)
        assertEquals(ChartHeaderLayout.ROW, choice.layout)
    }
}
