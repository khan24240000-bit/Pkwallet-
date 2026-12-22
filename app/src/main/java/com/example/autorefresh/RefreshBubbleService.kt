package com.example.autorefresh

import android.app.AlertDialog
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class RefreshBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var bubbleView: TextView
    private lateinit var bubbleParams: WindowManager.LayoutParams

    private val handler = Handler(Looper.getMainLooper())
    private var secondsLeft = 3

    private val refreshTick = object : Runnable {
        override fun run() {
            if (!RefreshState.isEnabled) {
                updateBubbleAppearance()
                return
            }

            if (secondsLeft > 0) {
                bubbleView.text = "${secondsLeft}s"
                secondsLeft--
                handler.postDelayed(this, 1000L)
            } else {
                RefreshState.serviceInstance?.triggerTargetRefresh()
                secondsLeft = RefreshState.intervalSeconds
                bubbleView.text = "↻"
                handler.postDelayed(this, 1000L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createBubble()
        updateBubbleAppearance()
    }

    private fun createBubble() {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        bubbleParams = WindowManager.LayoutParams(
            144,
            144,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 320
        }

        bubbleView = TextView(this).apply {
            text = "OFF"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#334155"))
                setStroke(4, Color.WHITE)
            }
            elevation = 14f
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        bubbleView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = bubbleParams.x
                    initialY = bubbleParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    bubbleParams.x = initialX + dx
                    bubbleParams.y = initialY + dy
                    windowManager.updateViewLayout(bubbleView, bubbleParams)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) openSettingsDialog()
                    true
                }
                else -> false
            }
        }

        windowManager.addView(bubbleView, bubbleParams)
    }

    private fun openSettingsDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 24)
            setBackgroundColor(Color.parseColor("#0F172A"))
        }

        val info = TextView(this).apply {
            text = "Active: ${RefreshState.currentActivePackage.ifBlank { "none" }}\nReloads: ${RefreshState.reloadCount}"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 13f
        }
        container.addView(info)

        val etPkg = EditText(this).apply {
            hint = "Target package (e.g. com.example.app)"
            setText(RefreshState.targetPackage)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            textSize = 13f
        }
        container.addView(etPkg)

        val btnUseActive = Button(this).apply {
            text = "Use Active App"
            setOnClickListener {
                val active = RefreshState.currentActivePackage
                if (active.isNotBlank()) {
                    RefreshState.targetPackage = active
                    etPkg.setText(active)
                }
            }
        }
        container.addView(btnUseActive)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 20, 0, 16)
        }

        fun makeIntervalBtn(sec: Int): Button = Button(this).apply {
            text = "${sec}s"
            setOnClickListener {
                RefreshState.intervalSeconds = sec
                secondsLeft = sec
                updateBubbleAppearance()
            }
        }

        row.addView(makeIntervalBtn(3))
        row.addView(makeIntervalBtn(4))
        row.addView(makeIntervalBtn(5))
        container.addView(row)

        val btnToggle = Button(this).apply {
            text = if (RefreshState.isEnabled) "TURN OFF" else "TURN ON"
            setBackgroundColor(Color.parseColor(if (RefreshState.isEnabled) "#EF4444" else "#10B981"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                RefreshState.targetPackage = etPkg.text.toString().trim()
                RefreshState.isEnabled = !RefreshState.isEnabled
                if (RefreshState.isEnabled) {
                    secondsLeft = RefreshState.intervalSeconds
                    startLoop()
                } else {
                    handler.removeCallbacks(refreshTick)
                    updateBubbleAppearance()
                }
                text = if (RefreshState.isEnabled) "TURN OFF" else "TURN ON"
                setBackgroundColor(Color.parseColor(if (RefreshState.isEnabled) "#EF4444" else "#10B981"))
            }
        }
        container.addView(btnToggle)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Settings (${RefreshState.intervalSeconds}s)")
            .setView(container)
            .setNegativeButton("Close", null)
            .create()

        val dialogType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        dialog.window?.setType(dialogType)
        dialog.show()
    }

    private fun startLoop() {
        handler.removeCallbacks(refreshTick)
        handler.post(refreshTick)
    }

    private fun updateBubbleAppearance() {
        bubbleView.text = if (RefreshState.isEnabled) "${secondsLeft}s" else "OFF"
        (bubbleView.background as? GradientDrawable)?.setColor(
            Color.parseColor(if (RefreshState.isEnabled) "#10B981" else "#334155")
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(refreshTick)
        if (::bubbleView.isInitialized) {
            windowManager.removeView(bubbleView)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
