package com.resilient.oneuicompanion.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val OneUiGlassBlur: Dp = 24.dp

@Composable
fun Modifier.oneUiGlass(
    shape: Shape,
    elevation: Dp = OneUiDimens.ElevationMd
): Modifier {
    val c = OneUi.colors
    val base = this
        .shadow(
            elevation = if (c.isDark) 0.dp else elevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.06f),
            spotColor = Color.Black.copy(alpha = 0.10f)
        )
        .clip(shape)
        .background(c.surface.copy(alpha = 0.88f))
        .border(1.dp, Color.White.copy(alpha = 0.14f), shape)

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        base
    } else {
        base
    }
}
