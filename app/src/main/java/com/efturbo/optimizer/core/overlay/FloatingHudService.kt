package com.efturbo.optimizer.core.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.efturbo.optimizer.core.monitor.DeviceMonitor
import kotlin.math.roundToInt

class FloatingHudService : Service() {

    private var windowManager: WindowManager? = null
    private var hudView: View? = null
    private var fpsText: TextView? = null
    private var statsText: TextView? = null
    private lateinit var monitor: DeviceMonitor

    private val handler = Handler(Looper.getMainLooper())
    private var frameCount = 0
    private var lastFpsTimestamp = 0L
    private var currentFps = 0
    private var isRunning = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning) return
            frameCount++
            if (lastFpsTimestamp == 0L) {
                lastFpsTimestamp = frameTimeNanos
            } else {
                val elapsed = frameTimeNanos - lastFpsTimestamp
                if (elapsed >= 1_000_000_000L) {
                    currentFps = ((frameCount * 1_000_000_000.0) / elapsed).roundToInt()
                    frameCount = 0
                    lastFpsTimestamp = frameTimeNanos
                }
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val updateRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val snap = monitor.readSnapshot()
            val tempColor = when {
                snap.batteryTempC >= 43f -> Color.parseColor("#FF5252")
                snap.batteryTempC >= 39f -> Color.parseColor("#FFB74D")
                else -> Color.parseColor("#00E676")
            }
            fpsText?.text = "FPS $currentFps"
            fpsText?.setTextColor(tempColor)
            val cpuText = if (snap.maxCpuMhz > 0) "${snap.maxCpuMhz}MHz" else "${snap.cpuCoresCount}C"
            statsText?.text = "  ${snap.batteryTempC}°C  •  ${snap.freeRamMb}MB  •  $cpuText"
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        monitor = DeviceMonitor(this)
        startForegroundNotification()
        if (Settings.canDrawOverlays(this)) {
            showOverlay()
            isRunning = true
            Choreographer.getInstance().postFrameCallback(frameCallback)
            handler.post(updateRunnable)
        } else {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacks(updateRunnable)
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        hudView?.let {
            runCatching { windowManager?.removeView(it) }
        }
        hudView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundNotification() {
        val channelId = "ef_turbo_hud_channel"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "eF-Turbo HUD",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("eF-Turbo مراقب الأداء يعمل")
            .setContentText("يعرض الفريمات والحرارة فوق لعبة eFootball")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()
        startForeground(2026, notification)
    }

    private fun showOverlay() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(28, 12, 24, 12)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#CC0A111C"))
                cornerRadius = 40f
                setStroke(2, Color.parseColor("#5500E676"))
            }
        }

        fpsText = TextView(this).apply {
            text = "FPS --"
            textSize = 12f
            setTextColor(Color.parseColor("#00E676"))
            typeface = Typeface.MONOSPACE
        }

        statsText = TextView(this).apply {
            text = "  --°C  •  --MB"
            textSize = 11f
            setTextColor(Color.parseColor("#E6F1FF"))
            typeface = Typeface.MONOSPACE
        }

        val closeBtn = TextView(this).apply {
            text = "  ✕"
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            setOnClickListener { stopSelf() }
        }

        container.addView(fpsText)
        container.addView(statsText)
        container.addView(closeBtn)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 120
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).roundToInt()
                    params.y = initialY + (event.rawY - touchY).roundToInt()
                    runCatching { windowManager?.updateViewLayout(container, params) }
                    true
                }
                else -> false
            }
        }

        hudView = container
        windowManager?.addView(container, params)
    }

    companion object {
        const val ACTION_STOP = "com.efturbo.optimizer.STOP_HUD"

        fun start(context: Context) {
            val intent = Intent(context, FloatingHudService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingHudService::class.java))
        }
    }
}
