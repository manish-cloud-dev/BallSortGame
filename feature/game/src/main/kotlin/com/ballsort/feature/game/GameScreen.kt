package com.ballsort.feature.game

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ballsort.core.designsystem.components.GlossyBall
import kotlinx.coroutines.CancellationException
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameScreen(
    onNavigateBack: () -> Unit,
    viewModel: GameViewModel = hiltViewModel()
) {
    val state by viewModel.gameState.collectAsStateWithLifecycle()
    val flyingBall by viewModel.flyingBall.collectAsStateWithLifecycle()

    val shakeCounters = remember { mutableStateMapOf<Int, Int>() }
    val slotCoordsMap = remember { mutableStateMapOf<Pair<Int, Int>, LayoutCoordinates>() }
    val rimCoordsMap = remember { mutableStateMapOf<Int, LayoutCoordinates>() }
    val overlayCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }

    PredictiveBackHandler { progress ->
        try {
            progress.collect { }
            onNavigateBack()
        } catch (_: CancellationException) {
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            if (event is GameUiEvent.ShakeTube) {
                shakeCounters[event.tubeId] = (shakeCounters[event.tubeId] ?: 0) + 1
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                )
            )
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "#${state.level}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(
                        onClick = viewModel::undoMove,
                        enabled = state.canUndo,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null)
                    }
                    FilledTonalIconButton(
                        onClick = viewModel::restartLevel,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val totalTubes = state.tubes.size.coerceAtLeast(1)
                val rows = if (totalTubes <= 5 || maxWidth > 620.dp) 1 else 2
                val perRow = (totalTubes + rows - 1) / rows
                val availableWidthPerTube = (maxWidth - (12.dp * (perRow - 1))) / perRow
                val ballSize = min((availableWidthPerTube - 14.dp).value, 46f).coerceAtLeast(28f).dp
                val density = LocalDensity.current

                Box(
                    modifier = Modifier.onGloballyPositioned { overlayCoords.value = it }
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        state.tubes.chunked(perRow).forEach { rowTubes ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowTubes.forEach { tube ->
                                    val hiddenSlot = flyingBall
                                        ?.takeIf { it.toTubeId == tube.id }
                                        ?.toSlotIndex

                                    TubeItem(
                                        tube = tube,
                                        isSelected = state.selectedTubeId == tube.id,
                                        hiddenTopSlotIndex = hiddenSlot,
                                        shakeTrigger = shakeCounters[tube.id] ?: 0,
                                        ballSize = ballSize,
                                        onRimCoords = { coords ->
                                            rimCoordsMap[tube.id] = coords
                                        },
                                        onSlotCoords = { slotIdx, coords ->
                                            slotCoordsMap[tube.id to slotIdx] = coords
                                        },
                                        onClick = { viewModel.onTubeTapped(tube.id) }
                                    )
                                }
                            }
                        }
                    }

                    val parent = overlayCoords.value
                    flyingBall?.let { anim ->
                        val startCoords = slotCoordsMap[anim.fromTubeId to anim.fromSlotIndex]
                        val endCoords = slotCoordsMap[anim.toTubeId to anim.toSlotIndex]
                        val srcRimCoords = rimCoordsMap[anim.fromTubeId]
                        val dstRimCoords = rimCoordsMap[anim.toTubeId]

                        if (parent != null && parent.isAttached &&
                            startCoords != null && startCoords.isAttached &&
                            endCoords != null && endCoords.isAttached &&
                            srcRimCoords != null && srcRimCoords.isAttached &&
                            dstRimCoords != null && dstRimCoords.isAttached
                        ) {
                            val start = parent.localPositionOf(
                                startCoords,
                                Offset(startCoords.size.width / 2f, startCoords.size.height / 2f)
                            )
                            val end = parent.localPositionOf(
                                endCoords,
                                Offset(endCoords.size.width / 2f, endCoords.size.height / 2f)
                            )
                            val halfBallPx = with(density) { (ballSize * 0.55f).toPx() }
                            val sourceRim = parent.localPositionOf(
                                srcRimCoords,
                                Offset(srcRimCoords.size.width / 2f, -halfBallPx)
                            )
                            val targetRim = parent.localPositionOf(
                                dstRimCoords,
                                Offset(dstRimCoords.size.width / 2f, -halfBallPx)
                            )

                            val progress = remember(anim.id) { Animatable(0f) }
                            LaunchedEffect(anim.id) {
                                progress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                                )
                                viewModel.onFlightFinished(anim.id)
                            }

                            val t = progress.value
                            val liftClearance = with(density) { 24.dp.toPx() }
                            val exitPoint = Offset(sourceRim.x, sourceRim.y - liftClearance)
                            val entryPoint = Offset(targetRim.x, targetRim.y - liftClearance)
                            val popStart = Offset(start.x, min(start.y, sourceRim.y))

                            val pos: Offset = when {
                                t < 0.22f -> {
                                    val st = t / 0.22f
                                    Offset(
                                        x = popStart.x,
                                        y = popStart.y + (exitPoint.y - popStart.y) * st
                                    )
                                }
                                t < 0.68f -> {
                                    val st = (t - 0.22f) / 0.46f
                                    val oneMinusSt = 1f - st
                                    val arcPeakY = min(exitPoint.y, entryPoint.y) - with(density) { 36.dp.toPx() }
                                    val control = Offset((exitPoint.x + entryPoint.x) / 2f, arcPeakY)
                                    Offset(
                                        x = oneMinusSt * oneMinusSt * exitPoint.x +
                                            2f * oneMinusSt * st * control.x + st * st * entryPoint.x,
                                        y = oneMinusSt * oneMinusSt * exitPoint.y +
                                            2f * oneMinusSt * st * control.y + st * st * entryPoint.y
                                    )
                                }
                                t < 0.90f -> {
                                    val st = (t - 0.68f) / 0.22f
                                    val easeIn = st * st
                                    Offset(
                                        x = entryPoint.x,
                                        y = entryPoint.y + (end.y - entryPoint.y) * easeIn
                                    )
                                }
                                else -> {
                                    val st = (t - 0.90f) / 0.10f
                                    val bounceHeight = with(density) { 6.dp.toPx() }
                                    val rebound = sin(st * Math.PI).toFloat() * bounceHeight
                                    Offset(x = end.x, y = end.y - rebound)
                                }
                            }

                            val ballPx = with(density) { (ballSize * 0.90f).toPx() }
                            GlossyBall(
                                ballColor = anim.color,
                                modifier = Modifier
                                    .size(ballSize * 0.90f)
                                    .offset {
                                        IntOffset(
                                            (pos.x - ballPx / 2f).roundToInt(),
                                            (pos.y - ballPx / 2f).roundToInt()
                                        )
                                    }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (state.isWon) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 6.dp,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        FilledTonalIconButton(
                            onClick = viewModel::nextLevel,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
