package com.example.nettoggle

import android.content.Context
import android.provider.Settings
import rikka.shizuku.Shizuku
import java.lang.reflect.Method

object ShizukuBridge {
    const val REQ_PERM = 4242

    fun isAlive(): Boolean = Shizuku.pingBinder()

    fun hasPermission(): Boolean =
        isAlive() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun requestPermission() {
        if (isAlive() && !hasPermission()) Shizuku.requestPermission(REQ_PERM)
    }

    private fun newProcess(cmd: Array<String>): Process? {
        return try {
            val m: Method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            m.isAccessible = true
            m.invoke(null, cmd, null, null) as? Process
        } catch (t: Throwable) {
            null
        }
    }

    fun setAirplaneMode(context: Context, enabled: Boolean): Boolean {
        if (!hasPermission()) return false
        return try {
            val cmds = arrayOf(
                "settings put global airplane_mode_on ${if (enabled) 1 else 0}",
                "am broadcast -a android.intent.action.AIRPLANE_MODE --ez state ${if (enabled) "true" else "false"}"
            )
            for (c in cmds) {
                val p = newProcess(arrayOf("sh", "-c", c)) ?: return false
                if (p.waitFor() != 0) return false
            }
            true
        } catch (t: Throwable) {
            false
        }
    }

    @Suppress("DEPRECATION")
    fun setNetworkEnabledOldApi(context: Context, enabled: Boolean): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE)
                    as android.net.ConnectivityManager
            val method = android.net.ConnectivityManager::class.java
                .getDeclaredMethod("setNetworkEnabled", Boolean::class.java)
            method.invoke(cm, enabled)
            true
        } catch (t: Throwable) {
            false
        }
    }

    fun isAirplaneModeOn(context: Context): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
}