package com.example.nettoggle

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.TextView
import androidx.core.app.NotificationCompat

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var view: View? = null
    private var label: TextView? = null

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

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80; y = 300
        }

        val tv = TextView(this).apply {
            text = "OFF"
            setTextColor(Color.WHITE)
            textSize = 18f
            setPadding(40, 24, 40, 24)
            setBackgroundColor(Color.parseColor("#CC333333"))
            setOnClickListener { toggle() }
        }
        label = tv
        view = tv
        try {
            wm.addView(tv, lp)
            updateLabel()
        } catch (t: Throwable) {
            stopSelf()
        }
    }

    private fun toggle() {
        val ctx = applicationContext
        val wantOff = !ShizukuBridge.isAirplaneModeOn(ctx)
        if (ShizukuBridge.hasPermission()) {
            ShizukuBridge.setAirplaneMode(ctx, wantOff)
        } else {
            ShizukuBridge.setNetworkEnabledOldApi(ctx, !wantOff)
        }
        updateLabel()
    }

    private fun updateLabel() {
        val off = ShizukuBridge.isAirplaneModeOn(this)
        val tv = label ?: return
        tv.text = if (off) "NET OFF" else "NET ON"
        tv.setBackgroundColor(
            if (off) Color.parseColor("#CC990000") else Color.parseColor("#CC007733")
        )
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