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
}
