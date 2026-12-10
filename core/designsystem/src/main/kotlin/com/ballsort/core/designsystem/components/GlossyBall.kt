package com.ballsort.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.ballsort.core.domain.model.BallColor

fun BallColor.toPalette(): Pair<Color, Color> = when (this) {
    BallColor.CRIMSON -> Color(0xFFFF5252) to Color(0xFF9B0000)
    BallColor.OCEAN -> Color(0xFF40C4FF) to Color(0xFF005B9F)
    BallColor.EMERALD -> Color(0xFF69F0AE) to Color(0xFF00701A)
    BallColor.AMBER -> Color(0xFFFFD740) to Color(0xFFC67100)
    BallColor.VIOLET -> Color(0xFFE040FB) to Color(0xFF6A0080)
    BallColor.CORAL -> Color(0xFFFF8A65) to Color(0xFFBF360C)
    BallColor.TEAL -> Color(0xFF64FFDA) to Color(0xFF00695C)
    BallColor.MAGENTA -> Color(0xFFFF4081) to Color(0xFF880E4F)
    BallColor.LIME -> Color(0xFFC6FF00) to Color(0xFF558B2F)
    BallColor.INDIGO -> Color(0xFF8C9EFF) to Color(0xFF1A237E)
    BallColor.GOLD -> Color(0xFFFFE57F) to Color(0xFF8D6E63)
    BallColor.SLATE -> Color(0xFFB0BEC5) to Color(0xFF263238)
}

@Composable
fun GlossyBall(
    ballColor: BallColor,
    modifier: Modifier = Modifier
) {
    val (lightTone, darkTone) = ballColor.toPalette()

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Drop shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.22f),
            radius = radius * 0.96f,
            center = center.copy(y = center.y + radius * 0.08f)
        )

        // 3D sphere radial body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lightTone, darkTone),
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                radius = radius * 1.25f
            ),
            radius = radius * 0.94f,
            center = center
        )

        // Specular glossy highlight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.78f), Color.Transparent),
                center = Offset(center.x - radius * 0.32f, center.y - radius * 0.34f),
                radius = radius * 0.42f
            ),
            radius = radius * 0.42f,
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.34f)
        )
    }
}
