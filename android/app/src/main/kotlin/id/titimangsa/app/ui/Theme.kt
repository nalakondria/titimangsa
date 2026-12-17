package id.titimangsa.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import id.titimangsa.core.Religion

val Sogan = Color(0xFF3D2314)
val SoganInk = Color(0xFFF6EADF)
val Merah = Color(0xFFC8102E)

private val Light = lightColorScheme(
    primary = Merah, onPrimary = Color.White,
    secondary = Sogan, onSecondary = SoganInk,
    background = Color.White, surface = Color.White, surfaceVariant = Color(0xFFFAF7F4),
    onBackground = Color(0xFF1B1511), onSurface = Color(0xFF1B1511), onSurfaceVariant = Color(0xFF6B5F56),
    outline = Color(0xFFE6DED6), outlineVariant = Color(0xFFE6DED6),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFFF5A6E), onPrimary = Color(0xFF2A0008),
    secondary = Color(0xFFE2A868), onSecondary = Sogan,
    background = Color(0xFF15110E), surface = Color(0xFF15110E), surfaceVariant = Color(0xFF1E1915),
    onBackground = Color(0xFFF2ECE6), onSurface = Color(0xFFF2ECE6), onSurfaceVariant = Color(0xFFB3A69B),
    outline = Color(0xFF3A312A), outlineVariant = Color(0xFF3A312A),
)

@Composable
fun TitimangsaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}

@Composable
fun religionColor(r: Religion): Color {
    val dark = isSystemInDarkTheme()
    return when (r) {
        Religion.NASIONAL -> if (dark) Color(0xFFFF5A6E) else Merah
        Religion.ISLAM -> if (dark) Color(0xFF4FD1A5) else Color(0xFF0B7A5C)
        Religion.KRISTEN -> if (dark) Color(0xFFC59BF0) else Color(0xFF6A1B9A)
        Religion.KATOLIK -> if (dark) Color(0xFF8FB8FF) else Color(0xFF1F4FB0)
        Religion.HINDU -> if (dark) Color(0xFFFFA25C) else Color(0xFFC2410C)
        Religion.BUDDHA -> if (dark) Color(0xFFF2C94C) else Color(0xFF9A6B00)
        Religion.KHONGHUCU -> if (dark) Color(0xFFFF8FC0) else Color(0xFFA3195B)
        Religion.KEJAWEN -> if (dark) Color(0xFFE2A868) else Color(0xFF8A5A2B)
        Religion.ASTRONOMI -> if (dark) Color(0xFFC9CCD4) else Color(0xFF5A5F6B)
    }
}
