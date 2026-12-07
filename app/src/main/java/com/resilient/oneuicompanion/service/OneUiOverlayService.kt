package com.resilient.oneuicompanion.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.resilient.oneuicompanion.shizuku.ShizukuManager
import com.resilient.oneuicompanion.ui.overlay.OverlayHostActivity
import java.io.File

class OneUiOverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    companion object {
        private const val CHANNEL_ID = "oneui_companion_overlay"
        private const val NOTIF_ID = 9001

        fun start(context: Context) {
            val intent = Intent(context, OneUiOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OneUiOverlayService::class.java))
        }
    }

    private lateinit var windowManager: WindowManager
    private var nowBarView: ComposeView? = null
    private var edgeTriggerView: ComposeView? = null

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        createNotificationChannel()
        startForeground(
            NOTIF_ID,
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("One UI 9 Companion Active")
                .setContentText("Now Bar, Split Quick Panel & AI Search ready")
                .setOngoing(true)
                .build()
        )

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        attachNowBarPill()
        attachEdgeTriggers()
    }

    private fun attachNowBarPill() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = 140
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@OneUiOverlayService)
            setViewTreeSavedStateRegistryOwner(this@OneUiOverlayService)
            setContent {
                val activities by NowBarNotificationService.activities.collectAsState()
                val active = activities.firstOrNull()

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE61A1C22), Color(0xE6252932))
                            )
                        )
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(28.dp))
                        .clickable {
                            OverlayHostActivity.launch(
                                this@OneUiOverlayService,
                                OverlayHostActivity.MODE_QUICK_PANEL
                            )
                        }
                        .animateContentSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            active?.isMedia == true -> Icons.Filled.MusicNote
                            active != null -> Icons.Filled.Notifications
                            else -> Icons.Filled.Bolt
                        },
                        contentDescription = null,
                        tint = if (active?.isMedia == true) Color(0xFF3E91FF) else Color(0xFF30D158),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = active?.title ?: "Now Bar • One UI 9",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(150.dp)
                    )
                }
            }
        }
        nowBarView = view
        windowManager.addView(view, params)
    }

    private fun attachEdgeTriggers() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = 0
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@OneUiOverlayService)
            setViewTreeSavedStateRegistryOwner(this@OneUiOverlayService)
            setContent {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                        .background(Color(0xB31C1C1E))
                        .border(
                            1.dp,
                            Color(0x28FFFFFF),
                            RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
                        )
                        .padding(vertical = 10.dp, horizontal = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Split Quick Panel Trigger
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A84FF))
                            .clickable {
                                OverlayHostActivity.launch(
                                    this@OneUiOverlayService,
                                    OverlayHostActivity.MODE_QUICK_PANEL
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Split Quick Panel",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Circle-to-Search / AI Screen Overlay Trigger (uses Shizuku screencap)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF5E5CE6), Color(0xFF3E91FF))
                                )
                            )
                            .clickable {
                                val shotPath = File(cacheDir, "ai_capture.png").absolutePath
                                ShizukuManager.getInstance(this@OneUiOverlayService)
                                    .captureScreenToPath(shotPath)
                                OverlayHostActivity.launch(
                                    this@OneUiOverlayService,
                                    OverlayHostActivity.MODE_AI_SEARCH,
                                    shotPath
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "AI Screen Search",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
        edgeTriggerView = view
        windowManager.addView(view, params)
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        nowBarView?.let { runCatching { windowManager.removeView(it) } }
        edgeTriggerView?.let { runCatching { windowManager.removeView(it) } }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "One UI 9 Companion",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }
}
