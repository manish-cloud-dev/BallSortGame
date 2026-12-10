package com.ballsort.core.domain.model

enum class BallColor {
    CRIMSON,
    OCEAN,
    EMERALD,
    AMBER,
    VIOLET,
    CORAL,
    TEAL,
    MAGENTA,
    LIME,
    INDIGO,
    GOLD,
    SLATE
}

data class Tube(
    val id: Int,
    val balls: List<BallColor>,
    val capacity: Int = MAX_CAPACITY
) {
    companion object {
        const val MAX_CAPACITY = 4
    }

    val isEmpty: Boolean get() = balls.isEmpty()
    val isFull: Boolean get() = balls.size >= capacity
    val topBall: BallColor? get() = balls.lastOrNull()
    val isSolved: Boolean
        get() = isEmpty || (balls.size == capacity && balls.distinct().size == 1)
}

data class MoveRecord(
    val fromTubeId: Int,
    val toTubeId: Int
)

data class GameState(
    val level: Int = 1,
    val tubes: List<Tube> = emptyList(),
    val selectedTubeId: Int? = null,
    val undoStack: List<MoveRecord> = emptyList(),
    val moveCount: Int = 0,
    val isWon: Boolean = false
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty() && !isWon
}
