package com.vxnqr

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.io.InputStream

class MainActivity : ComponentActivity() {
    private lateinit var resultText: TextView
    private lateinit var preview: ImageView

    private val projectionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val i = Intent(this, CaptureService::class.java).apply {
                    action = CaptureService.ACTION_CAPTURE
                    putExtra(CaptureService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(CaptureService.EXTRA_RESULT_DATA, result.data)
                }
                startForegroundService(i)
                resultText.text = "Screen capture started. Check the saved capture in app storage."
                Toast.makeText(this, "Capture started", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Screen capture permission was not granted", Toast.LENGTH_LONG).show()
            }
        }

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) analyzeSelectedImage(uri)
        }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildHomeScreen()
        if (Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (intent?.action == OverlayService.ACTION_OPEN_CAPTURE) requestCapture()
    }

    private fun buildHomeScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 28)
            setBackgroundColor(0xFF0B1220.toInt())
        }
        fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 8, 0, 8)
            }
        fun button(label: String, action: () -> Unit): Button =
            Button(this).apply {
                text = label
                isAllCaps = false
                setOnClickListener { action() }
            }

        page.addView(text("VXNQR", 30f, 0xFF63E6BE.toInt(), true))
        page.addView(text("AI FOREX CHART ANALYZER", 13f, 0xFFB8C5D6.toInt(), true))
        page.addView(text(
            "SMC  •  ICT  •  PRICE ACTION\\nTimeframes: 5M · 15M · 30M · 1H · 4H · 1D · 1W",
            14f, 0xFFE2E8F0.toInt()
        ))
        page.addView(button("SELECT TRADINGVIEW SCREENSHOT") {
            imagePicker.launch("image/*")
        })
        page.addView(button("ENABLE FLOATING PANEL") {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            } else {
                startService(Intent(this, OverlayService::class.java))
                toast("Floating panel enabled")
            }
        })
        page.addView(button("START SCREEN CAPTURE") {
            if (Settings.canDrawOverlays(this)) {
                startService(Intent(this, OverlayService::class.java))
            }
            requestCapture()
        })

        preview = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(0xFF111827.toInt())
        }
        page.addView(preview, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 420
        ))

        page.addView(text("ANALYSIS RESULT", 18f, 0xFF63E6BE.toInt(), true))
        resultText = text(
            "NO CONFIRMATION\\nSelect a TradingView screenshot to run visual screening. " +
                "No trading signal is produced until all required detectors and data sources are validated.",
            14f, 0xFFE2E8F0.toInt()
        )
        page.addView(resultText)
        page.addView(text(
            "Development build: image screening detects colored pixel regions only. " +
                "It does not yet recognize OHLC, BOS/CHoCH, FVG, order blocks, or live prices. " +
                "No automatic trades.",
            12f, 0xFF94A3B8.toInt()
        ))

        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(scroll)
    }

    private fun analyzeSelectedImage(uri: Uri) {
        try {
            val bitmap = contentResolver.openInputStream(uri).use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: throw IllegalArgumentException("Could not decode selected image")
            preview.setImageBitmap(bitmap)
            val report = ChartAnalyzer.analyze(bitmap)
            resultText.text = report.toDisplayText()
            getSharedPreferences("vxnqr", MODE_PRIVATE).edit()
                .putString("last_analysis", report.toDisplayText())
                .putString("last_image_uri", uri.toString())
                .apply()
        } catch (e: Exception) {
            resultText.text = "NO CONFIRMATION\\nImage processing failed: ${e.message ?: "unknown error"}"
        }
    }

    fun requestCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as android.media.projection.MediaProjectionManager
        projectionLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
