package com.ballsort.feature.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ballsort.core.designsystem.components.GlossyBall
import com.ballsort.core.domain.model.Tube
import kotlin.math.roundToInt

@Composable
fun TubeItem(
    tube: Tube,
    isSelected: Boolean,
    hiddenTopSlotIndex: Int?,
    shakeTrigger: Int,
    ballSize: Dp,
    onRimPositioned: (rimCenterInRoot: Offset) -> Unit,
    onSlotPositioned: (slotIndex: Int, centerInRoot: Offset) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }
    val density = LocalDensity.current

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val keyframes = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
            for (target in keyframes) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 38))
            }
        }
    }

    val liftOffset by animateDpAsState(
        targetValue = if (isSelected) (-24).dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ballLift"
    )

    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        tube.isSolved && !tube.isEmpty -> Color(0xFF4CAF50)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }

    val tubeWidth = ballSize + 14.dp
    val tubeHeight = (ballSize * tube.capacity) + 22.dp

    Column(
        modifier = modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(26.dp))

        Box(
            modifier = Modifier
                .width(tubeWidth)
                .height(tubeHeight)
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    val halfBallPx = with(density) { (ballSize * 0.55f).toPx() }
                    onRimPositioned(
                        Offset(
                            x = pos.x + coords.size.width / 2f,
                            y = pos.y - halfBallPx
                        )
                    )
                }
                .drawBehind {
                    val strokePx = 2.5.dp.toPx()
                    val cornerRadius = size.width / 2f
                    val glassBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.04f)
                        )
                    )

                    val path = Path().apply {
                        moveTo(strokePx, 0f)
                        lineTo(strokePx, size.height - cornerRadius)
                        arcTo(
                            rect = Rect(
                                left = strokePx,
                                top = size.height - 2 * cornerRadius,
                                right = size.width - strokePx,
                                bottom = size.height - strokePx
                            ),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = -180f,
                            forceMoveTo = false
                        )
                        lineTo(size.width - strokePx, 0f)
                    }

                    drawPath(path = path, brush = glassBrush)
                    drawPath(
                        path = path,
                        color = borderColor,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    drawRoundRect(
                        color = borderColor.copy(alpha = 0.35f),
                        topLeft = Offset(0f, -2.dp.toPx()),
                        size = Size(size.width, 4.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                }
                .padding(bottom = 8.dp, start = 7.dp, end = 7.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                for (slotIndex in (tube.capacity - 1) downTo 0) {
                    val ball = tube.balls.getOrNull(slotIndex)
                    val isTopBall = slotIndex == tube.balls.lastIndex
                    val isHidden = hiddenTopSlotIndex == slotIndex

                    Box(
                        modifier = Modifier
                            .size(ballSize)
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                val center = Offset(
                                    x = pos.x + coords.size.width / 2f,
                                    y = pos.y + coords.size.height / 2f
                                )
                                onSlotPositioned(slotIndex, center)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (ball != null && !isHidden) {
                            GlossyBall(
                                ballColor = ball,
                                modifier = Modifier
                                    .size(ballSize * 0.90f)
                                    .offset(y = if (isTopBall) liftOffset else 0.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
