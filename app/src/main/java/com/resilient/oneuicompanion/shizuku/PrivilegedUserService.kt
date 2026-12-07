package com.resilient.oneuicompanion.shizuku

import android.os.Process
import androidx.annotation.Keep
import kotlin.system.exitProcess

class PrivilegedUserService @Keep constructor() : IPrivilegedBridge.Stub() {

    override fun getUid(): Int = Process.myUid()

    override fun setWifiEnabled(enabled: Boolean): Boolean {
        val state = if (enabled) "enabled" else "disabled"
        return runShell("cmd wifi set-wifi-enabled $state")
    }

    override fun setMobileDataEnabled(enabled: Boolean): Boolean {
        val state = if (enabled) "enable" else "disable"
        return runShell("svc data $state")
    }

    override fun setBluetoothEnabled(enabled: Boolean): Boolean {
        val state = if (enabled) "enable" else "disable"
        return runShell("cmd bluetooth_manager $state")
    }

    override fun setAirplaneModeEnabled(enabled: Boolean): Boolean {
        val flag = if (enabled) "1" else "0"
        return runShell("settings put global airplane_mode_on $flag") &&
            runShell("am broadcast -a android.intent.action.AIRPLANE_MODE --ez state $enabled")
    }

    override fun setDarkModeEnabled(enabled: Boolean): Boolean {
        val mode = if (enabled) "yes" else "no"
        return runShell("cmd uimode night $mode")
    }

    override fun setAnimationScale(scale: Float): Boolean {
        val s = scale.coerceIn(0.0f, 2.0f).toString()
        return runShell("settings put global window_animation_scale $s") &&
            runShell("settings put global transition_animation_scale $s") &&
            runShell("settings put global animator_duration_scale $s")
    }

    override fun setStatusBarIconBlacklist(blacklistCsv: String): Boolean {
        val sanitized = blacklistCsv.replace("\"", "").trim()
        return if (sanitized.isEmpty()) {
            runShell("settings delete secure icon_blacklist")
        } else {
            runShell("settings put secure icon_blacklist \"$sanitized\"")
        }
    }

    override fun captureScreenToPath(outputPath: String): Boolean {
        if (outputPath.contains("..") || !outputPath.endsWith(".png")) return false
        return runShell("screencap -p \"$outputPath\"")
    }

    override fun lockScreenNow(): Boolean {
        return runShell("input keyevent 223") || runShell("input keyevent 26")
    }

    override fun destroy() {
        exitProcess(0)
    }

    private fun runShell(command: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }
}
