package com.example.nettoggle

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var view: View? = null
    private var label: TextView? = null
    private var lastState: Boolean = false

    private val rainbowBright = intArrayOf(
        Color.parseColor("#FFFF3B30"),
        Color.parseColor("#FFFF9500"),
        Color.parseColor("#FFFFCC00"),
        Color.parseColor("#34C759"),
        Color.parseColor("#007AFF"),
        Color.parseColor("#AF52DE")
    )

    private val rainbowDark = intArrayOf(
        Color.parseColor("#99222222"),
        Color.parseColor("#99333333"),
        Color.parseColor("#99444444"),
        Color.parseColor("#99222222"),
        Color.parseColor("#99333333"),
        Color.parseColor("#99444444")
    )

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        try {
            startForeground(1, buildNotification())
        } catch (t: Throwable) {
            stopSelf()
            return
        }
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        addOverlay()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(
                CHANNEL, "NetToggle", NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val stop = PendingIntent.getService(
            this, 0, Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle("NetToggle")
            .setContentText("Nút nổi đang chạy")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setOngoing(true)
            .addAction(0, "Dừng", stop)
            .build()
    }

    private fun addOverlay() {
        val type = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

        val size = (72 * resources.displayMetrics.density).toInt()

        val lp = WindowManager.LayoutParams(
            size,
            size,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80; y = 300
        }

        val tv = TextView(this).apply {
            text = "Lương"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            setShadowLayer(4f, 0f, 0f, Color.BLACK)
            isClickable = true
            isFocusable = true
            setOnClickListener { toggle() }
        }
        label = tv
        view = tv
        try {
            wm.addView(tv, lp)
            lastState = ShizukuBridge.isAirplaneModeOn(this)
            updateLabel()
        } catch (t: Throwable) {
            stopSelf()
        }
    }

    private fun rainbowDrawable(colors: IntArray): GradientDrawable {
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            shape = GradientDrawable.OVAL
            gradientType = GradientDrawable.LINEAR_GRADIENT
            setStroke(4, Color.parseColor("#66FFFFFF"))
        }
    }

    private fun toggle() {
        Toast.makeText(this, "Toggle clicked", Toast.LENGTH_SHORT).show()
        val ctx = applicationContext
        val wantOff = !lastState
        if (ShizukuBridge.hasPermission()) {
            ShizukuBridge.setAirplaneMode(ctx, wantOff)
        } else {
            ShizukuBridge.setNetworkEnabledOldApi(ctx, !wantOff)
        }
        lastState = wantOff
        updateLabel()
    }

    private fun updateLabel() {
        val tv = label ?: return
        tv.text = "Lương"
        tv.background = rainbowDrawable(if (lastState) rainbowDark else rainbowBright)
    }

    override fun onDestroy() {
        super.onDestroy()
        val v = view
        if (v != null) runCatching { wm.removeView(v) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) stopSelf()
        return START_STICKY
    }

    companion object {
        const val CHANNEL = "nettoggle"
        const val ACTION_STOP = "com.example.nettoggle.STOP"
        fun start(ctx: Context) {
            ctx.startForegroundService(Intent(ctx, OverlayService::class.java))
        }
    }
}