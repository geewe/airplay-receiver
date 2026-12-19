package io.github.jqssun.airplay.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

// tvOS / Apple TV inspired dark palette, shared with the TvBoxSettings app.
// primary doubles as the D-pad focus ring colour, so it follows the design's cyan focus.
private val TvDarkColors = darkColorScheme(
    primary = Color(0xFF5AC8FA),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1D4ED8),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF30D158),
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF14332A),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0B1224),
    background = Color(0xFF070B16),
    onBackground = Color(0xFFF5F7FB),
    surface = Color(0xFF161C2B),
    onSurface = Color(0xFFF5F7FB),
    surfaceVariant = Color(0xFF232A3C),
    onSurfaceVariant = Color(0xFFB9C1D2),
    surfaceContainer = Color(0xFF1A2133),
    surfaceContainerHigh = Color(0xFF222B40),
    surfaceContainerHighest = Color(0xFF2A344C),
    outline = Color(0xFF3A4660),
    outlineVariant = Color(0xFF2A3348),
    error = Color(0xFFFF6B6B),
    onError = Color.White,
)

@Composable
fun AirPlayTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(colorScheme = TvDarkColors, content = content)
}

// Design palette from ui-mockup/*.html (1280x720 reference, 1dp ≈ 1px in Compose).
object DesignPalette {
    val AccentStart = Color(0xFF5AC8FA)      // #5AC8FA gradient start
    val AccentEnd = Color(0xFF7C5CFF)        // #7C5CFF gradient end
    val GlassFill = Color(0x14FFFFFF)        // glass white 8%
    val GlassFillHigh = Color(0x1FFFFFFF)    // glass white 12%
    val GlassBorder = Color(0x29FFFFFF)      // 1px white 16% hairline
    val Green = Color(0xFF30D158)            // running / live
    val Red = Color(0xFFFF3D5F)              // LIVE / destructive
    val Dim = Color(0xFF8E8E93)              // switched-off grey
    val BgTop = Color(0xFF0A1430)            // deep blue-purple background
    val BgBottom = Color(0xFF120C28)

    val accentBrush: Brush get() = Brush.linearGradient(listOf(AccentStart, AccentEnd))
    val glassBrush: Brush get() = Brush.linearGradient(listOf(Color(0x1AFFFFFF), Color(0x0BFFFFFF)))
}

// One soft colour blob of a design background (the mockups blur radial gradients).
data class DesignGlow(val color: Color, val size: Dp, val x: Float, val y: Float)

// Deep blue-purple base gradient plus blurred radial light blobs.
@Composable
fun DesignBackground(
    modifier: Modifier = Modifier,
    base: Brush,
    glows: List<DesignGlow> = emptyList(),
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight
        Box(Modifier.matchParentSize().background(base)) {
            glows.forEach { glow ->
                Box(
                    Modifier.size(glow.size)
                        .offset(
                            x = width * glow.x - glow.size / 2f,
                            y = height * glow.y - glow.size / 2f
                        )
                        .background(Brush.radialGradient(listOf(glow.color, Color.Transparent)))
                )
            }
        }
    }
}
