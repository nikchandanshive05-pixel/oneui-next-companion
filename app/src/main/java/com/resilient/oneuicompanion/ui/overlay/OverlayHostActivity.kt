package com.resilient.oneuicompanion.ui.overlay

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resilient.oneuicompanion.service.NowBarNotificationService
import com.resilient.oneuicompanion.service.OneUiAccessibilityService
import com.resilient.oneuicompanion.shizuku.ShizukuManager
import com.resilient.oneuicompanion.shizuku.ShizukuStatus
import com.resilient.oneuicompanion.ui.theme.OneUiTheme
import java.io.File

class OverlayHostActivity : ComponentActivity() {

    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_SHOT_PATH = "shot_path"
        const val MODE_QUICK_PANEL = "quick_panel"
        const val MODE_AI_SEARCH = "ai_search"

        fun launch(context: Context, mode: String, shotPath: String? = null) {
            val intent = Intent(context, OverlayHostActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_MODE, mode)
                if (shotPath != null) putExtra(EXTRA_SHOT_PATH, shotPath)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_QUICK_PANEL
        val shotPath = intent.getStringExtra(EXTRA_SHOT_PATH)
        val shizuku = ShizukuManager.getInstance(this)
        shizuku.startListening()

        setContent {
            OneUiTheme(darkTheme = true) {
                when (mode) {
                    MODE_AI_SEARCH -> AiScreenSearchOverlay(
                        shotPath = shotPath,
                        onDismiss = { finish() }
                    )
                    else -> SplitQuickPanelScreen(
                        shizuku = shizuku,
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
private fun SplitQuickPanelScreen(
    shizuku: ShizukuManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val shizukuStatus by shizuku.status.collectAsState()
    val activities by NowBarNotificationService.activities.collectAsState()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var wifiOn by remember { mutableStateOf(true) }
    var dataOn by remember { mutableStateOf(true) }
    var btOn by remember { mutableStateOf(false) }
    var darkOn by remember { mutableStateOf(true) }
    var airplaneOn by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }

    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / maxVol.toFloat())
    }
    var brightness by remember { mutableFloatStateOf(0.7f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(top = 56.dp, start = 18.dp, end = 18.dp, bottom = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {},
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Panel • One UI 9",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when (shizukuStatus) {
                        ShizukuStatus.CONNECTED_ROOT -> "Shizuku Root"
                        ShizukuStatus.CONNECTED_ADB -> "Shizuku ADB"
                        else -> "No Shizuku"
                    },
                    color = Color(0xFF3E91FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // One UI 9 Split Quick Panel Primary Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OneUiTile(
                    icon = Icons.Filled.Wifi,
                    label = "Wi-Fi",
                    active = wifiOn,
                    modifier = Modifier.weight(1f)
                ) {
                    wifiOn = !wifiOn
                    if (!shizuku.setWifiEnabled(wifiOn)) {
                        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                    }
                }
                OneUiTile(
                    icon = Icons.Filled.Bluetooth,
                    label = "Bluetooth",
                    active = btOn,
                    modifier = Modifier.weight(1f)
                ) {
                    btOn = !btOn
                    if (!shizuku.setBluetoothEnabled(btOn)) {
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    }
                }
            }

            // Secondary Circle Toggles Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xCC1C1D22))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OneUiCircleToggle(Icons.Filled.CellTower, "Data", dataOn) {
                    dataOn = !dataOn
                    if (!shizuku.setMobileDataEnabled(dataOn)) {
                        context.startActivity(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS))
                    }
                }
                OneUiCircleToggle(Icons.Filled.DarkMode, "Dark", darkOn) {
                    darkOn = !darkOn
                    shizuku.setDarkModeEnabled(darkOn)
                }
                OneUiCircleToggle(Icons.Filled.FlashlightOn, "Torch", torchOn) {
                    torchOn = !torchOn
                    toggleTorch(context, torchOn)
                }
                OneUiCircleToggle(Icons.Filled.AirplanemodeActive, "Flight", airplaneOn) {
                    airplaneOn = !airplaneOn
                    if (!shizuku.setAirplaneModeEnabled(airplaneOn)) {
                        context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
                    }
                }
                OneUiCircleToggle(Icons.Filled.Lock, "Lock", false) {
                    if (!shizuku.lockScreen()) {
                        OneUiAccessibilityService.instance?.lockScreen()
                    }
                    onDismiss()
                }
            }

            // Brightness & Volume Sliders
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xCC1C1D22))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.BrightnessHigh, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF3E91FF)
                        ),
                        modifier = Modifier.weight(1f).padding(start = 10.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VolumeUp, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Slider(
                        value = vol,
                        onValueChange = { value ->
                            vol = value
                            audioManager.setStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                (value * maxVol).toInt().coerceIn(0, maxVol),
                                0
                            )
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF3E91FF)
                        ),
                        modifier = Modifier.weight(1f).padding(start = 10.dp)
                    )
                }
            }

            // Media & Live Now Bar Card
            val mediaTitle = activities.firstOrNull { it.isMedia }?.title ?: "Media Output"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xCC1C1D22))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MusicNote, null, tint = Color(0xFF3E91FF))
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(mediaTitle, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(
                        Icons.Filled.SkipPrevious, null, tint = Color.White,
                        modifier = Modifier.size(26.dp).clickable {
                            dispatchMedia(audioManager, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                        }
                    )
                    Icon(
                        if (audioManager.isMusicActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        null, tint = Color.White,
                        modifier = Modifier.size(28.dp).clickable {
                            dispatchMedia(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                        }
                    )
                    Icon(
                        Icons.Filled.SkipNext, null, tint = Color.White,
                        modifier = Modifier.size(26.dp).clickable {
                            dispatchMedia(audioManager, KeyEvent.KEYCODE_MEDIA_NEXT)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AiScreenSearchOverlay(
    shotPath: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val screenshotBmp = remember(shotPath) {
        shotPath?.let { path ->
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD90A0B0E))
            .padding(top = 48.dp, start = 18.dp, end = 18.dp, bottom = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = Color(0xFF3E91FF))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Circle to Search • Galaxy AI",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp).clickable { onDismiss() }
                )
            }

            if (screenshotBmp != null) {
                Image(
                    bitmap = screenshotBmp,
                    contentDescription = "Captured Screen",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF1C1D22), Color(0xFF121318)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Connect Shizuku to auto-capture any screen for AI Search",
                        color = Color(0xAAFFFFFF),
                        fontSize = 13.sp
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Ask AI or search the web...", color = Color(0x88FFFFFF)) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = Color.White) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF1C1D22),
                        unfocusedContainerColor = Color(0xFF1C1D22),
                        focusedBorderColor = Color(0xFF3E91FF),
                        unfocusedBorderColor = Color(0x33FFFFFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                                putExtra(SearchManager.QUERY, query.ifBlank { "Samsung One UI" })
                            }
                            runCatching { context.startActivity(searchIntent) }
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E91FF)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Search Web")
                    }
                    Button(
                        onClick = {
                            val lensIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://lens.google.com/")
                            )
                            runCatching { context.startActivity(lensIntent) }
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C2E)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Visual Search")
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUiTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (active) Color(0xFF3E91FF) else Color(0xCC1C1D22))
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, label, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OneUiCircleToggle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFF3E91FF) else Color(0xFF2C2D33))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text(label, color = Color(0xCCFFFFFF), fontSize = 11.sp)
    }
}

private fun dispatchMedia(audioManager: AudioManager, keyCode: Int) {
    runCatching {
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}

private fun toggleTorch(context: Context, enabled: Boolean) {
    runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val camId = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        if (camId != null) cm.setTorchMode(camId, enabled)
    }
}
