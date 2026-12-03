package andromedvn.heuristic.activity.tracker.domain

enum class ChartHeaderLayout {
    ROW,
    STACK
}

data class ChartHeaderChoice(
    val text: String,
    val layout: ChartHeaderLayout
)

/** Chooses readable precision and layout without shrinking or clipping text. */
object ChartHeaderPrecision {
    fun choose(
        compact: String,
        detailed: String?,
        availablePx: Int,
        measure: (String) -> Int
    ): ChartHeaderChoice {
        require(availablePx >= 0) { "availablePx must not be negative" }
        if (detailed != null && measure(detailed) <= availablePx) {
            return ChartHeaderChoice(detailed, ChartHeaderLayout.ROW)
        }
        val layout = if (measure(compact) <= availablePx) ChartHeaderLayout.ROW else ChartHeaderLayout.STACK
        return ChartHeaderChoice(compact, layout)
    }

    /** Keeps a single-line row only when the title side and value side both fit. */
    fun chooseInRow(
        compact: String,
        detailed: String?,
        label: String?,
        maxWidthPx: Int,
        leftContentWidthPx: Int,
        spacingPx: Int,
        maxValueWidthPx: Int,
        measure: (String) -> Int
    ): ChartHeaderChoice {
        require(maxWidthPx >= 0 && leftContentWidthPx >= 0 && spacingPx >= 0 && maxValueWidthPx >= 0)
        val available = (maxWidthPx - leftContentWidthPx - spacingPx).coerceAtLeast(0)
        val choice = choose(compact, detailed, minOf(available, maxValueWidthPx), measure)
        val rightWidth = maxOf(measure(choice.text), label?.let(measure) ?: 0)
        return if (choice.layout == ChartHeaderLayout.ROW && rightWidth <= available) {
            choice
        } else {
            // Keep the original compact side-by-side header. A longer detailed
            // value may lose precision, but it never moves the total below the title.
            ChartHeaderChoice(compact, ChartHeaderLayout.ROW)
        }
    }
}
