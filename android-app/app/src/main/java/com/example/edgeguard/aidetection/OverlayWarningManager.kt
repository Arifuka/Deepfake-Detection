package com.example.edgeguard.aidetection

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.edgeguard.OverlayAlertCategory
import com.example.edgeguard.R

class OverlayWarningManager(context: Context) {

    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var currentOverlayView: View? = null
    private var lastShownTimestampMs = 0L
    private var lastShownCategory: OverlayAlertCategory? = null
    private val cooldownMs = 8000L // Elak pop-up kategori sama muncul berulang kali dalam 8 saat

    private val autoDismissRunnable = Runnable { dismissWarning() }

    fun showAiWarning(
        source: String,
        category: OverlayAlertCategory = OverlayAlertCategory.FAKE
    ) {
        if (!Settings.canDrawOverlays(appContext)) return

        val now = SystemClock.elapsedRealtime()
        // Benarkan kemas kini serta-merta jika kategori berubah (cth. dari Partially Fake ke Fake),
        // tetapi kekalkan cooldown 8 saat jika kategori adalah sama.
        if (category == lastShownCategory && (now - lastShownTimestampMs) < cooldownMs) return
        lastShownTimestampMs = now
        lastShownCategory = category

        // Pilih teks & warna kad kontras tinggi mengikut 3 kategori baharu
        val (titleText, descText, cardHexColor) = when (category) {
            OverlayAlertCategory.PARTIAL_FAKE -> Triple(
                appContext.getString(R.string.alert_partial_fake_title),
                appContext.getString(R.string.alert_partial_fake_desc),
                "#BF360C" // Jingga gelap kontras tinggi (Amaran separa palsu)
            )
            OverlayAlertCategory.FAKE -> Triple(
                appContext.getString(R.string.alert_fake_title),
                appContext.getString(R.string.alert_fake_desc),
                "#B71C1C" // Merah gelap kontras tinggi (Amaran video palsu)
            )
            OverlayAlertCategory.AI_GENERATED -> Triple(
                appContext.getString(R.string.alert_ai_label_title),
                appContext.getString(R.string.alert_ai_label_desc),
                "#263238" // Kelabu gelap / slate kontras tinggi (Makluman label AI)
            )
        }

        val okButtonText = appContext.getString(R.string.btn_ok)

        mainHandler.post {
            dismissWarning() // Buang amaran lama jika masih terbuka

            val container = LinearLayout(appContext).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(48, 36, 48, 36)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(cardHexColor))
                    cornerRadius = 32f
                    setStroke(4, Color.WHITE)
                }
            }

            val titleView = TextView(appContext).apply {
                text = "⚠️ $titleText"
                setTextColor(Color.WHITE)
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
            }

            val bodyView = TextView(appContext).apply {
                text = descText
                setTextColor(Color.WHITE)
                textSize = 17f
                setPadding(0, 14, 0, 24)
            }

            val closeButton = Button(appContext).apply {
                text = okButtonText
                setTextColor(Color.parseColor(cardHexColor))
                textSize = 17f
                setTypeface(null, Typeface.BOLD)
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 20f
                }
                setOnClickListener { dismissWarning() }
            }

            container.addView(titleView)
            container.addView(bodyView)
            container.addView(closeButton)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = 140
            }

            try {
                windowManager.addView(container, params)
                currentOverlayView = container
                mainHandler.postDelayed(autoDismissRunnable, 7000L)
            } catch (e: Exception) {
                currentOverlayView = null
            }
        }
    }

    fun dismissWarning() {
        mainHandler.removeCallbacks(autoDismissRunnable)
        currentOverlayView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            } finally {
                currentOverlayView = null
            }
        }
    }
}