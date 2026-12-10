package com.ballsort.core.domain.engine

import com.ballsort.core.domain.model.GameState
import com.ballsort.core.domain.model.MoveRecord
import com.ballsort.core.domain.model.Tube
import javax.inject.Inject

sealed interface MoveResult {
    data class Success(val newState: GameState, val move: MoveRecord) : MoveResult
    data class Selected(val newState: GameState) : MoveResult
    data object Deselected : MoveResult
    data class Invalid(val tubeId: Int) : MoveResult
}

class BallSortEngine @Inject constructor() {

    fun onTubeTapped(state: GameState, tappedTubeId: Int): MoveResult {
        if (state.isWon) return MoveResult.Invalid(tappedTubeId)
        val tappedTube = state.tubes.find { it.id == tappedTubeId }
            ?: return MoveResult.Invalid(tappedTubeId)

        val currentSelectedId = state.selectedTubeId

        // Case 1: No tube selected yet -> try selecting tapped tube
        if (currentSelectedId == null) {
            return if (tappedTube.isEmpty) {
                MoveResult.Invalid(tappedTubeId)
            } else {
                MoveResult.Selected(state.copy(selectedTubeId = tappedTubeId))
            }
        }

        // Case 2: Tapped the already-selected tube -> deselect (no-op self-move prevented)
        if (currentSelectedId == tappedTubeId) {
            return MoveResult.Deselected
        }

        // Case 3: Attempt move from selected tube to tapped target tube
        val sourceTube = state.tubes.find { it.id == currentSelectedId }
            ?: return MoveResult.Invalid(tappedTubeId)

        if (!canMove(sourceTube, tappedTube)) {
            return MoveResult.Invalid(tappedTubeId)
        }

        val movingBall = sourceTube.topBall ?: return MoveResult.Invalid(tappedTubeId)
        val updatedTubes = state.tubes.map { tube ->
            when (tube.id) {
                sourceTube.id -> tube.copy(balls = tube.balls.dropLast(1))
                tappedTube.id -> tube.copy(balls = tube.balls + movingBall)
                else -> tube
            }
        }

        val move = MoveRecord(fromTubeId = sourceTube.id, toTubeId = tappedTube.id)
        val won = checkWinCondition(updatedTubes)

        val nextState = state.copy(
            tubes = updatedTubes,
            selectedTubeId = null,
            undoStack = state.undoStack + move,
            moveCount = state.moveCount + 1,
            isWon = won
        )
        return MoveResult.Success(nextState, move)
    }

    fun canMove(source: Tube, target: Tube): Boolean {
        if (source.id == target.id) return false
        val ballToMove = source.topBall ?: return false
        if (target.isFull) return false
        val targetTop = target.topBall
        return targetTop == null || targetTop == ballToMove
    }

    fun undo(state: GameState): GameState {
        if (!state.canUndo) return state
        val lastMove = state.undoStack.last()
        val targetTube = state.tubes.find { it.id == lastMove.toTubeId } ?: return state
        val sourceTube = state.tubes.find { it.id == lastMove.fromTubeId } ?: return state
        val ballToReturn = targetTube.topBall ?: return state

        val revertedTubes = state.tubes.map { tube ->
            when (tube.id) {
                targetTube.id -> tube.copy(balls = tube.balls.dropLast(1))
                sourceTube.id -> tube.copy(balls = tube.balls + ballToReturn)
                else -> tube
            }
        }

        return state.copy(
            tubes = revertedTubes,
            selectedTubeId = null,
            undoStack = state.undoStack.dropLast(1),
            moveCount = (state.moveCount - 1).coerceAtLeast(0),
            isWon = false
        )
    }

    fun checkWinCondition(tubes: List<Tube>): Boolean {
        return tubes.isNotEmpty() && tubes.all { it.isSolved }
    }
}
