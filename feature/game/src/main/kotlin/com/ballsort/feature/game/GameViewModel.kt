package com.ballsort.feature.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ballsort.core.designsystem.feedback.FeedbackController
import com.ballsort.core.domain.engine.BallSortEngine
import com.ballsort.core.domain.engine.LevelGenerator
import com.ballsort.core.domain.engine.MoveResult
import com.ballsort.core.domain.model.BallColor
import com.ballsort.core.domain.model.GameState
import com.ballsort.core.domain.repository.GamePreferencesRepository
import com.ballsort.core.domain.repository.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FlyingBallAnimation(
    val id: Long,
    val color: BallColor,
    val fromTubeId: Int,
    val fromSlotIndex: Int,
    val toTubeId: Int,
    val toSlotIndex: Int
)

sealed interface GameUiEvent {
    data class ShakeTube(val tubeId: Int) : GameUiEvent
}

@HiltViewModel
class GameViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val engine: BallSortEngine,
    private val levelGenerator: LevelGenerator,
    private val preferencesRepository: GamePreferencesRepository,
    private val feedbackController: FeedbackController
) : ViewModel() {

    private val initialLevel: Int = savedStateHandle.get<Int>("level") ?: 1

    private val _gameState = MutableStateFlow(createInitialState(initialLevel))
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _flyingBall = MutableStateFlow<FlyingBallAnimation?>(null)
    val flyingBall: StateFlow<FlyingBallAnimation?> = _flyingBall.asStateFlow()

    private val _uiEvents = MutableSharedFlow<GameUiEvent>(extraBufferCapacity = 4)
    val uiEvents = _uiEvents.asSharedFlow()

    private val prefs: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private fun createInitialState(level: Int): GameState {
        return GameState(
            level = level,
            tubes = levelGenerator.generateLevel(level)
        )
    }

    fun onTubeTapped(tubeId: Int) {
        if (_flyingBall.value != null) return
        val current = _gameState.value
        val sound = prefs.value.soundEnabled
        val haptics = prefs.value.hapticsEnabled

        when (val result = engine.onTubeTapped(current, tubeId)) {
            is MoveResult.Selected -> {
                feedbackController.onSelect(sound, haptics)
                _gameState.value = result.newState
            }
            is MoveResult.Deselected -> {
                feedbackController.onSelect(sound, haptics)
                _gameState.update { it.copy(selectedTubeId = null) }
            }
            is MoveResult.Invalid -> {
                feedbackController.onInvalid(sound, haptics)
                _gameState.update { it.copy(selectedTubeId = null) }
                _uiEvents.tryEmit(GameUiEvent.ShakeTube(result.tubeId))
            }
            is MoveResult.Success -> {
                val fromTube = current.tubes.first { it.id == result.move.fromTubeId }
                val toTube = current.tubes.first { it.id == result.move.toTubeId }
                val movedColor = fromTube.topBall ?: return

                _flyingBall.value = FlyingBallAnimation(
                    id = System.nanoTime(),
                    color = movedColor,
                    fromTubeId = fromTube.id,
                    fromSlotIndex = fromTube.balls.lastIndex,
                    toTubeId = toTube.id,
                    toSlotIndex = toTube.balls.size
                )
                _gameState.value = result.newState

                if (result.newState.isWon) {
                    feedbackController.onWin(sound, haptics)
                    viewModelScope.launch {
                        preferencesRepository.unlockLevel(result.newState.level + 1)
                    }
                } else {
                    feedbackController.onDrop(sound, haptics)
                }
            }
        }
    }

    fun onFlightFinished(animationId: Long) {
        if (_flyingBall.value?.id == animationId) {
            _flyingBall.value = null
        }
    }

    fun undoMove() {
        if (_flyingBall.value != null) return
        val current = _gameState.value
        if (!current.canUndo) return
        feedbackController.onSelect(prefs.value.soundEnabled, prefs.value.hapticsEnabled)
        _gameState.value = engine.undo(current)
    }

    fun restartLevel() {
        _flyingBall.value = null
        feedbackController.onSelect(prefs.value.soundEnabled, prefs.value.hapticsEnabled)
        _gameState.value = createInitialState(_gameState.value.level)
    }

    fun nextLevel() {
        _flyingBall.value = null
        val next = _gameState.value.level + 1
        _gameState.value = createInitialState(next)
    }
}
