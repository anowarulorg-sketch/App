package com.vxnqr

/**
 * Conservative combined-strategy decision gate.
 * It never treats pixel color counts as a strategy vote.
 */
object StrategyFusionEngine {
    val configuredTimeframes = listOf("5M", "15M", "30M", "1H", "4H", "1D", "1W")
    enum class Direction { BULLISH, BEARISH, NEUTRAL, UNKNOWN }

    data class StrategyEvidence(
        val smc: Direction = Direction.UNKNOWN,
        val ict: Direction = Direction.UNKNOWN,
        val priceAction: Direction = Direction.UNKNOWN,
        val evidenceCount: Int = 0
    )
    data class TimeframeEvidence(val timeframe: String, val strategies: StrategyEvidence)
    data class Decision(
        val label: String,
        val direction: Direction,
        val agreementPercent: Int?,
        val analyzedTimeframes: List<String>,
        val explanation: String
    )

    fun evaluate(input: List<TimeframeEvidence>): Decision {
        val byTf = input.associateBy { it.timeframe.uppercase() }
        val missing = configuredTimeframes.filterNot { byTf.containsKey(it) }
        if (missing.isNotEmpty()) return Decision(
            "NO CONFIRMATION", Direction.UNKNOWN, null, byTf.keys.toList(),
            "Missing timeframe evidence: ${missing.joinToString()}."
        )
        val votes = mutableListOf<Direction>()
        for (tf in configuredTimeframes) {
            val e = byTf.getValue(tf).strategies
            val familyVotes = listOf(e.smc, e.ict, e.priceAction)
            if (e.evidenceCount <= 0 || familyVotes.any {
                    it == Direction.UNKNOWN || it == Direction.NEUTRAL
                }) return Decision(
                "NO CONFIRMATION", Direction.UNKNOWN, null, configuredTimeframes,
                "Insufficient or neutral strategy evidence on $tf."
            )
            votes.addAll(familyVotes)
        }
        val bullish = votes.count { it == Direction.BULLISH }
        val bearish = votes.count { it == Direction.BEARISH }
        val agreement = (maxOf(bullish, bearish) * 100) / votes.size
        return when {
            bullish == votes.size -> Decision("BULLISH", Direction.BULLISH, agreement,
                configuredTimeframes, "All strategy families agree bullish.")
            bearish == votes.size -> Decision("BEARISH", Direction.BEARISH, agreement,
                configuredTimeframes, "All strategy families agree bearish.")
            else -> Decision("NO CONFIRMATION", Direction.UNKNOWN, agreement,
                configuredTimeframes, "Strategy disagreement detected.")
        }
    }

    fun noDataDecision() = Decision(
        "NO CONFIRMATION", Direction.UNKNOWN, null, emptyList(),
        "No validated chart or live market evidence is connected yet."
    )
}
