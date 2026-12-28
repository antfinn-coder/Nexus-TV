package org.nexustv.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.nexustv.models.ThemeMode
import org.nexustv.models.WallpaperMode
import java.util.Calendar

@Composable
fun Wallpaper(mode: WallpaperMode, customUri: String?, theme: ThemeMode, animate: Boolean) {
    val context = LocalContext.current
    val image by produceState<Bitmap?>(null, mode, customUri) {
        value = if (mode == WallpaperMode.CUSTOM && customUri != null) decode(context, customUri) else null
    }
    val hour by produceState(currentHour()) {
        while (true) {
            value = currentHour()
            delay(60_000)
        }
    }
    val light = theme == ThemeMode.LIGHT
    val bitmap = image
    Box(Modifier.fillMaxSize()) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            // Lapisan tipis supaya teks tetap terbaca di atas foto apa pun.
            Box(Modifier.fillMaxSize().background(if (light) Color(0x99FFFFFF) else Color(0x99000000)))
        } else {
            val (top, bottom, glow) = palette(mode, hour, light)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, bottom))))
            if (mode != WallpaperMode.BLACK) Glow(glow, animate)
        }
    }
}

@Composable
private fun Glow(color: Color, animate: Boolean) {
    val shift: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "wallpaper").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(30_000, easing = LinearEasing), RepeatMode.Reverse),
            label = "shift",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val center = Offset(size.width * (0.2f + 0.6f * shift.value), size.height * 0.15f)
        val radius = size.width * 0.55f
        drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), center, radius), radius, center)
    }
}

private fun palette(mode: WallpaperMode, hour: Int, light: Boolean): Triple<Color, Color, Color> {
    if (light) return Triple(Color(0xFFDDE8FF), Color(0xFFF7F4FA), Color(0x55FFFFFF))
    return when (mode) {
        WallpaperMode.BLACK -> Triple(Color.Black, Color.Black, Color.Transparent)
        WallpaperMode.NAVY -> Triple(Color(0xFF0B1638), Color(0xFF05070F), Color(0x333B6CFF))
        WallpaperMode.AURORA -> Triple(Color(0xFF06222B), Color(0xFF0B0716), Color(0x5533E0A1))
        else -> when (hour) {
            in 5..10 -> Triple(Color(0xFF1D3B66), Color(0xFF0B1020), Color(0x55FFB27A))
            in 11..15 -> Triple(Color(0xFF12477A), Color(0xFF081426), Color(0x4466D4FF))
            in 16..18 -> Triple(Color(0xFF3A1F55), Color(0xFF0C0A1C), Color(0x55FF7A59))
            else -> Triple(Color(0xFF0A1030), Color(0xFF03040A), Color(0x33795CFF))
        }
    }
}

private fun currentHour() = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

private suspend fun decode(context: Context, uri: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val parsed = Uri.parse(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 1920 || bounds.outHeight / sample > 1920) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()
}
