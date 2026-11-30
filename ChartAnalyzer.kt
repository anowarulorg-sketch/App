package com.vxnqr

import android.graphics.Bitmap

object ChartAnalyzer {
    data class Report(
        val recognition: ChartRecognitionEngine.Result,
        val finalDecision: String = "NO CONFIRMATION",
        val decisionReason: String =
            "Pixel recognition alone cannot validate SMC, ICT, Price Action, or multi-timeframe agreement."
    ) {
        fun toDisplayText(): String = buildString {
            appendLine("VISUAL SCREENING")
            appendLine("Image: ${recognition.imageWidth} × ${recognition.imageHeight}")
            appendLine("Candle-like candidates: ${recognition.candidates.size}")
            appendLine("Green-dominant: ${recognition.bullishDominant}")
            appendLine("Red-dominant: ${recognition.bearishDominant}")
            appendLine()
            appendLine("FINAL RESULT: $finalDecision")
            appendLine(decisionReason)
            appendLine()
            append(recognition.note)
        }
    }

    fun analyze(bitmap: Bitmap): Report =
        Report(ChartRecognitionEngine.analyze(bitmap))

    fun analyzePlaceholder(): String =
        StrategyFusionEngine.noDataDecision().let { "${it.label}: ${it.explanation}" }
}
