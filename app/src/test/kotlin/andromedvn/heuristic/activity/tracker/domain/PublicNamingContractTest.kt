package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PublicNamingContractTest {
    @Test
    fun `public strings do not call labeled activity offline activity`() {
        val oldWording = Regex("offline (activity|activities|logs|gaps)", RegexOption.IGNORE_CASE)
        val offenders = mutableListOf<String>()

        File("src/main/kotlin").walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            file.readLines().forEachIndexed { index, line ->
                if (line.contains('"') && oldWording.containsMatchIn(line)) {
                    offenders += "${file.name}:${index + 1}: ${line.trim().take(160)}"
                }
            }
        }

        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun `the tour teaches the chosen public name`() {
        assertTrue(DashboardTourSteps.steps.any { it.copy.contains("Labeled Activity") })
    }

    @Test
    fun `dashboard subtitle uses the short plus form`() {
        val source = File("src/main/kotlin/andromedvn/heuristic/activity/tracker/ui/screens/DashboardScreen.kt").readText()
        assertTrue(source.contains("subTitle = \"App + Labeled Activities\""))
    }
}
