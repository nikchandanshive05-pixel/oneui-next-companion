package com.resilient.oneuicompanion

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resilient.oneuicompanion.service.OneUiOverlayService
import com.resilient.oneuicompanion.shizuku.ShizukuManager
import com.resilient.oneuicompanion.shizuku.ShizukuStatus
import com.resilient.oneuicompanion.ui.overlay.OverlayHostActivity
import com.resilient.oneuicompanion.ui.theme.OneUiTheme

class MainActivity : ComponentActivity() {

    private lateinit var shizukuManager: ShizukuManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        shizukuManager = ShizukuManager.getInstance(this)

        setContent {
            OneUiTheme(darkTheme = true) {
                CompanionDashboard(shizukuManager = shizukuManager)
            }
        }
    }
}

@Composable
private fun CompanionDashboard(shizukuManager: ShizukuManager) {
    val context = LocalContext.current
    val shizukuStatus by shizukuManager.status.collectAsState()
    var overlayRunning by remember { mutableStateOf(false) }

    DisposableEffect(shizukuManager) {
        shizukuManager.startListening()
        onDispose { shizukuManager.stopListening() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0E))
            .padding(top = 56.dp, start = 20.dp, end = 20.dp, bottom = 28.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "One UI 9 Companion",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Brings Now Bar, Split Quick Panel & AI Screen Search onto your stock One UI 5.1 (Galaxy S20 FE) without replacing your Home Launcher.",
            color = Color(0xAAFFFFFF),
            fontSize = 14.sp
        )

        // 1. Shizuku Card
        DashboardCard(
            title = "1. Shizuku Privileged Bridge",
            subtitle = when (shizukuStatus) {
                ShizukuStatus.CONNECTED_ROOT -> "Connected as Root (UID 0). All system toggles & screencap ready."
                ShizukuStatus.CONNECTED_ADB -> "Connected via ADB (UID 2000). Quick Panel, Dark Mode & AI Screencap ready."
                ShizukuStatus.PERMISSION_REQUIRED -> "Shizuku running! Tap below to grant permission."
                ShizukuStatus.NOT_INSTALLED_OR_STOPPED -> "Start Shizuku via Wireless Debugging to unlock system toggles."
            }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { shizukuManager.requestPermission() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E91FF))
                ) {
                    Text("Connect Shizuku")
                }
                Button(
                    onClick = {
                        context.packageManager
                            .getLaunchIntentForPackage("moe.shizuku.privileged.api")
                            ?.let { context.startActivity(it) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2D33))
                ) {
                    Text("Open Shizuku")
                }
            }
        }

        // 2. Now Bar & Edge Overlay Service
        DashboardCard(
            title = "2. Now Bar & Edge Triggers",
            subtitle = "Draws the One UI 9 Now Bar pill & right-edge Quick Panel / AI Search triggers over any app."
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (!Settings.canDrawOverlays(context)) {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        } else {
                            if (overlayRunning) {
                                OneUiOverlayService.stop(context)
                                overlayRunning = false
                            } else {
                                OneUiOverlayService.start(context)
                                overlayRunning = true
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (overlayRunning) Color(0xFFFF453A) else Color(0xFF30D158)
                    )
                ) {
                    Text(
                        text = when {
                            !Settings.canDrawOverlays(context) -> "Grant Overlay Permission"
                            overlayRunning -> "Stop Overlay"
                            else -> "Start Now Bar Overlay"
                        },
                        color = if (overlayRunning) Color.White else Color.Black,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 3. Permissions & Live Previews
        DashboardCard(
            title = "3. Live Notifications & Previews",
            subtitle = "Enable Notification Access for live Media/Alerts in Now Bar, or preview panels right now."
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2D33))
                    ) {
                        Text("Notification Access")
                    }
                    Button(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2D33))
                    ) {
                        Text("Accessibility")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            OverlayHostActivity.launch(context, OverlayHostActivity.MODE_QUICK_PANEL)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E91FF))
                    ) {
                        Text("Preview Quick Panel")
                    }
                    Button(
                        onClick = {
                            OverlayHostActivity.launch(context, OverlayHostActivity.MODE_AI_SEARCH)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E5CE6))
                    ) {
                        Text("Preview AI Search")
                    }
                }
            }
        }

        // 4. Shizuku Animation Scale Tuner (One UI 9 snappy feel)
        DashboardCard(
            title = "4. One UI 9 Snappy Motion (Shizuku)",
            subtitle = "Tune global system transition speed on One UI 5.1."
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(0.5f, 0.75f, 1.0f).forEach { scale ->
                    Button(
                        onClick = { shizukuManager.setAnimationScale(scale) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2D33))
                    ) {
                        Text("${scale}x")
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF17181D))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = Color(0x99FFFFFF), fontSize = 13.sp)
        Spacer(modifier = Modifier.height(2.dp))
        content()
    }
}
