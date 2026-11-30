package com.vxnqr

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight on-device visual pre-processor.
 *
 * It identifies saturated red/green pixel runs that resemble chart candles.
 * This is NOT OCR and does NOT recover OHLC values or prove a candle pattern.
 */
object ChartRecognitionEngine {
    data class CandleCandidate(
        val left: Int,
        val right: Int,
        val top: Int,
        val bottom: Int,
        val bullishPixels: Int,
        val bearishPixels: Int
    ) {
        val directionHint: String
            get() = when {
                bullishPixels > bearishPixels * 1.35 -> "GREEN-DOMINANT"
                bearishPixels > bullishPixels * 1.35 -> "RED-DOMINANT"
                else -> "MIXED"
            }
    }

    data class Result(
        val imageWidth: Int,
        val imageHeight: Int,
        val candidates: List<CandleCandidate>,
        val bullishDominant: Int,
        val bearishDominant: Int,
        val note: String
    )

    fun analyze(bitmap: Bitmap): Result {
        if (bitmap.width < 80 || bitmap.height < 80) {
            return Result(bitmap.width, bitmap.height, emptyList(), 0, 0,
                "Image is too small for chart-region screening.")
        }

        val w = bitmap.width
        val h = bitmap.height
        // Ignore common TradingView header, bottom toolbar and side price scale.
        val left = (w * 0.04f).toInt().coerceAtLeast(0)
        val right = (w * 0.90f).toInt().coerceAtMost(w)
        val top = (h * 0.10f).toInt().coerceAtLeast(0)
        val bottom = (h * 0.86f).toInt().coerceAtMost(h)
        val scanW = right - left
        val scanH = bottom - top

        val pixels = IntArray(scanW * scanH)
        bitmap.getPixels(pixels, 0, scanW, left, top, scanW, scanH)

        val redByX = IntArray(scanW)
        val greenByX = IntArray(scanW)
        val topByX = IntArray(scanW) { scanH }
        val bottomByX = IntArray(scanW) { -1 }

        val hsv = FloatArray(3)
        for (y in 0 until scanH) {
            val row = y * scanW
            for (x in 0 until scanW) {
                val color = pixels[row + x]
                Color.colorToHSV(color, hsv)
                val hue = hsv[0]
                val saturation = hsv[1]
                val value = hsv[2]
                if (saturation < 0.38f || value < 0.22f) continue

                val isGreen = hue in 72f..170f
                val isRed = hue <= 13f || hue >= 345f
                if (!isGreen && !isRed) continue

                if (isGreen) greenByX[x]++
                if (isRed) redByX[x]++
                topByX[x] = min(topByX[x], y)
                bottomByX[x] = max(bottomByX[x], y)
            }
        }

        // Candidate x columns require more than isolated anti-aliased pixels.
        val active = BooleanArray(scanW) { x ->
            redByX[x] + greenByX[x] >= 2 && bottomByX[x] >= topByX[x]
        }

        val found = mutableListOf<CandleCandidate>()
        var x = 0
        while (x < scanW) {
            if (!active[x]) { x++; continue }
            val start = x
            var lastActive = x
            var gap = 0
            x++
            while (x < scanW && x - start <= 26) {
                if (active[x]) {
                    lastActive = x
                    gap = 0
                } else {
                    gap++
                    if (gap > 2) break
                }
                x++
            }
            val end = lastActive
            val width = end - start + 1
            if (width <= 22) {
                var t = scanH
                var b = -1
                var red = 0
                var green = 0
                for (cx in start..end) {
                    if (bottomByX[cx] >= 0) {
                        t = min(t, topByX[cx])
                        b = max(b, bottomByX[cx])
                    }
                    red += redByX[cx]
                    green += greenByX[cx]
                }
                val height = b - t + 1
                if (height >= 5 && red + green >= 6) {
                    found += CandleCandidate(
                        left + start, left + end, top + t, top + b, green, red
                    )
                }
            }
            if (x <= start) x = start + 1
        }

        val bull = found.count { it.directionHint == "GREEN-DOMINANT" }
        val bear = found.count { it.directionHint == "RED-DOMINANT" }
        val note = if (found.isEmpty()) {
            "No reliable red/green candle-like regions found. Try a clearer chart screenshot."
        } else {
            "Visual candidates found. These are pixel regions only, not validated OHLC candles."
        }
        return Result(w, h, found, bull, bear, note)
    }
}
