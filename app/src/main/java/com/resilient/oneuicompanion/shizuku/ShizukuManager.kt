package com.resilient.oneuicompanion.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.resilient.oneuicompanion.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

enum class ShizukuStatus {
    NOT_INSTALLED_OR_STOPPED,
    PERMISSION_REQUIRED,
    CONNECTED_ADB,
    CONNECTED_ROOT
}

class ShizukuManager(private val context: Context) {

    companion object {
        private const val REQUEST_CODE_SHIZUKU = 2001

        @Volatile
        var shared: ShizukuManager? = null
            private set

        fun getInstance(context: Context): ShizukuManager {
            return shared ?: synchronized(this) {
                shared ?: ShizukuManager(context.applicationContext).also { shared = it }
            }
        }
    }

    private val _status = MutableStateFlow(ShizukuStatus.NOT_INSTALLED_OR_STOPPED)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private var bridge: IPrivilegedBridge? = null

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, PrivilegedUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("oneui_shizuku")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            bridge = IPrivilegedBridge.Stub.asInterface(service)
            val uid = runCatching { bridge?.uid ?: 2000 }.getOrDefault(2000)
            _status.value = if (uid == 0) ShizukuStatus.CONNECTED_ROOT else ShizukuStatus.CONNECTED_ADB
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            bridge = null
            refreshStatus()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener { refreshStatus() }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        bridge = null
        _status.value = ShizukuStatus.NOT_INSTALLED_OR_STOPPED
    }
    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU &&
                grantResult == PackageManager.PERMISSION_GRANTED
            ) {
                bindBridge()
            } else {
                refreshStatus()
            }
        }

    fun startListening() {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshStatus()
    }

    fun stopListening() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
    }

    fun refreshStatus() {
        if (!Shizuku.pingBinder()) {
            _status.value = ShizukuStatus.NOT_INSTALLED_OR_STOPPED
            return
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!granted) {
            _status.value = ShizukuStatus.PERMISSION_REQUIRED
            return
        }
        if (bridge == null) bindBridge()
    }

    fun requestPermission() {
        if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
        } else {
            bindBridge()
        }
    }

    private fun bindBridge() {
        runCatching { Shizuku.bindUserService(userServiceArgs, userServiceConnection) }
    }

    fun setWifiEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setWifiEnabled(enabled) == true }.getOrDefault(false)

    fun setMobileDataEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setMobileDataEnabled(enabled) == true }.getOrDefault(false)

    fun setBluetoothEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setBluetoothEnabled(enabled) == true }.getOrDefault(false)

    fun setAirplaneModeEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setAirplaneModeEnabled(enabled) == true }.getOrDefault(false)

    fun setDarkModeEnabled(enabled: Boolean): Boolean =
        runCatching { bridge?.setDarkModeEnabled(enabled) == true }.getOrDefault(false)

    fun setAnimationScale(scale: Float): Boolean =
        runCatching { bridge?.setAnimationScale(scale) == true }.getOrDefault(false)

    fun captureScreenToPath(path: String): Boolean =
        runCatching { bridge?.captureScreenToPath(path) == true }.getOrDefault(false)

    fun lockScreen(): Boolean =
        runCatching { bridge?.lockScreenNow() == true }.getOrDefault(false)
}
