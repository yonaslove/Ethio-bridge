package et.ethiobridge.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = JewelCyan,
    onPrimary = SurfaceWhite,
    primaryContainer = JewelCyan.copy(alpha = 0.12f),
    onPrimaryContainer = JewelCyan,
    secondary = SlateSteelBlue,
    onSecondary = SurfaceWhite,
    background = AlabasterBackground,
    onBackground = DeepCharcoal,
    surface = SurfaceWhite,
    onSurface = DeepCharcoal,
    surfaceVariant = MistyRose,
    onSurfaceVariant = DeepCharcoal,
    outline = WarmTaupe
)

@Composable
fun EthioBridgeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
