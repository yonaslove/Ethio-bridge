package et.ethiobridge.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import et.ethiobridge.app.ui.theme.DeepCharcoal
import et.ethiobridge.app.ui.theme.JewelCyan
import et.ethiobridge.app.ui.theme.SuccessGreen

@Composable
fun EthioBridgeLogo(
    size: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.24f))
    ) {
        val w = this.size.width
        val h = this.size.height

        // Upper Jewel Cyan sky
        drawRoundRect(
            color = JewelCyan,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.24f, h * 0.24f)
        )

        // Lower Deep Charcoal bridge deck
        drawRect(
            color = DeepCharcoal,
            topLeft = Offset(0f, h * 0.67f),
            size = Size(w, h * 0.33f)
        )

        // Bridge Arch (matching ic_launcher_foreground.xml)
        val archPath = Path().apply {
            moveTo(w * 0.17f, h * 0.60f)
            cubicTo(
                w * 0.17f, h * 0.30f,
                w * 0.33f, h * 0.18f,
                w * 0.50f, h * 0.18f
            )
            cubicTo(
                w * 0.67f, h * 0.18f,
                w * 0.83f, h * 0.30f,
                w * 0.83f, h * 0.60f
            )
            lineTo(w * 0.71f, h * 0.60f)
            cubicTo(
                w * 0.71f, h * 0.40f,
                w * 0.61f, h * 0.31f,
                w * 0.50f, h * 0.31f
            )
            cubicTo(
                w * 0.39f, h * 0.31f,
                w * 0.29f, h * 0.40f,
                w * 0.29f, h * 0.60f
            )
            close()
        }
        drawPath(path = archPath, color = Color.White)

        // Center bridge pillar
        drawRect(
            color = Color(0xFFF2F1EF),
            topLeft = Offset(w * 0.44f, h * 0.60f),
            size = Size(w * 0.12f, h * 0.18f)
        )

        // Emerald beacon dot above arch
        drawCircle(
            color = SuccessGreen,
            radius = w * 0.065f,
            center = Offset(w * 0.50f, h * 0.17f)
        )
    }
}
