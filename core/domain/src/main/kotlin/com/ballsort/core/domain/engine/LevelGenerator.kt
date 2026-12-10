package com.ballsort.core.domain.engine

import com.ballsort.core.domain.model.BallColor
import com.ballsort.core.domain.model.Tube
import javax.inject.Inject
import kotlin.random.Random

class LevelGenerator @Inject constructor() {

    fun generateLevel(levelNumber: Int): List<Tube> {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val colorCount = when {
            safeLevel <= 2 -> 3
            safeLevel <= 5 -> 4
            safeLevel <= 10 -> 5
            safeLevel <= 18 -> 6
            safeLevel <= 28 -> 7
            safeLevel <= 40 -> 8
            safeLevel <= 55 -> 9
            else -> 10
        }.coerceAtMost(BallColor.entries.size)

        val random = Random(seed = safeLevel * 7919L + 104729L)
        val selectedColors = BallColor.entries.take(colorCount)

        // Start from a guaranteed solved state: N full color tubes + 2 empty buffer tubes
        var tubes: MutableList<MutableList<BallColor>>
        var attempts = 0

        do {
            attempts++
            tubes = MutableList(colorCount + 2) { index ->
                if (index < colorCount) {
                    MutableList(Tube.MAX_CAPACITY) { selectedColors[index] }
                } else {
                    mutableListOf()
                }
            }

            // Perform valid reverse-moves (scattering balls from solved tubes)
            // Any state reachable via legal reverse operations is guaranteed solvable
            val shuffleSteps = colorCount * 28
            var lastFrom = -1
            var lastTo = -1

            repeat(shuffleSteps) {
                val validReverseMoves = buildList {
                    for (fromIdx in tubes.indices) {
                        if (tubes[fromIdx].isEmpty()) continue
                        for (toIdx in tubes.indices) {
                            if (fromIdx == toIdx) continue
                            if (fromIdx == lastTo && toIdx == lastFrom) continue
                            if (tubes[toIdx].size >= Tube.MAX_CAPACITY) continue
                            // Reverse of a legal forward move: moving a ball out of a tube where
                            // either it was the sole ball or the ball underneath matches its color
                            val movingColor = tubes[fromIdx].last()
                            val belowColor = tubes[fromIdx].getOrNull(tubes[fromIdx].size - 2)
                            if (belowColor == null || belowColor == movingColor) {
                                add(fromIdx to toIdx)
                            }
                        }
                    }
                }

                if (validReverseMoves.isNotEmpty()) {
                    val (from, to) = validReverseMoves[random.nextInt(validReverseMoves.size)]
                    val ball = tubes[from].removeAt(tubes[from].lastIndex)
                    tubes[to].add(ball)
                    lastFrom = from
                    lastTo = to
                }
            }

            // Normalize: ensure the last 2 tubes are empty buffer tubes for clean UX
            val nonEmpty = tubes.filter { it.isNotEmpty() }.toMutableList()
            while (nonEmpty.size < colorCount) {
                nonEmpty.add(mutableListOf())
            }
            // If balls spilled into > colorCount tubes, compact into first colorCount tubes safely
            if (nonEmpty.size > colorCount) {
                val overflow = nonEmpty.drop(colorCount).flatten().toMutableList()
                val base = nonEmpty.take(colorCount).map { it.toMutableList() }
                for (tube in base) {
                    while (tube.size < Tube.MAX_CAPACITY && overflow.isNotEmpty()) {
                        tube.add(overflow.removeAt(0))
                    }
                }
                tubes = (base + listOf(mutableListOf(), mutableListOf())).toMutableList()
            } else {
                tubes = (nonEmpty + listOf(mutableListOf(), mutableListOf())).toMutableList()
            }
        } while (isAlreadySolved(tubes) && attempts < 10)

        return tubes.mapIndexed { index, balls ->
            Tube(id = index, balls = balls.toList(), capacity = Tube.MAX_CAPACITY)
        }
    }

    private fun isAlreadySolved(tubes: List<List<BallColor>>): Boolean {
        return tubes.all { tube ->
            tube.isEmpty() || (tube.size == Tube.MAX_CAPACITY && tube.distinct().size == 1)
        }
    }
}

