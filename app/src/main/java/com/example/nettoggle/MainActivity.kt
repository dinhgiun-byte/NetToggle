package com.example.nettoggle

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    OverlayService.CHANNEL, "NetToggle",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }
        val btnStart = Button(this).apply {
            text = "Bật nút nổi"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName"))
                    )
                    Toast.makeText(this@MainActivity,
                        "Cấp quyền hiển thị trên ứng dụng khác rồi quay lại",
                        Toast.LENGTH_LONG).show()
                } else if (!ShizukuBridge.isAlive()) {
                    Toast.makeText(this@MainActivity,
                        "Chưa chạy Shizuku. Khởi động Shizuku rồi quay lại.",
                        Toast.LENGTH_LONG).show()
                } else if (!ShizukuBridge.hasPermission()) {
                    ShizukuBridge.requestPermission()
                    Toast.makeText(this@MainActivity,
                        "Chấp nhận yêu cầu quyền Shizuku", Toast.LENGTH_SHORT).show()
                } else {
                    OverlayService.start(this@MainActivity)
                    Toast.makeText(this@MainActivity,
                        "Nút nổi đã bật. Kéo để di chuyển.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val btnStop = Button(this).apply {
            text = "Tắt nút nổi"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
            }
        }
        root.addView(btnStart)
        root.addView(btnStop)
        setContentView(root)
    }
}