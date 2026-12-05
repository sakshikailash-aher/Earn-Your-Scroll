package com.earnyourscroll.app.domain

import kotlin.math.abs
import kotlin.random.Random

data class ZipPuzzle(
    val gridSize: Int,
    val checkpoints: Map<Int, Int>, // cellIndex -> checkpointNumber (1..maxCheckpoint)
    val maxCheckpoint: Int,
    val solutionPath: List<Int>
)

/**
 * Pure Kotlin 4x4 Zip path-connect puzzle engine for the 2-minute Normal Game.
 * Connects checkpoints 1..5 in ascending order while visiting all 16 cells once.
 */
object ZipPuzzleEngine {
    private const val GRID_SIZE = 4
    private val CHECKPOINT_STOPS = listOf(0, 4, 9, 12, 15)

    private val BASE_PATHS = listOf(
        listOf(0, 1, 2, 3, 7, 6, 5, 4, 8, 9, 10, 11, 15, 14, 13, 12),
        listOf(0, 1, 2, 3, 7, 11, 15, 14, 13, 12, 8, 4, 5, 6, 10, 9),
        listOf(0, 4, 8, 12, 13, 9, 5, 1, 2, 3, 7, 6, 10, 11, 15, 14),
        listOf(1, 0, 4, 5, 9, 8, 12, 13, 14, 15, 11, 10, 6, 2, 3, 7)
    )

    fun createPuzzle(random: Random = Random.Default): ZipPuzzle {
        val base = BASE_PATHS[random.nextInt(BASE_PATHS.size)]
        val rotation = random.nextInt(4)
        val flipX = random.nextBoolean()
        val reverse = random.nextBoolean()

        var transformed = base.map { transformIndex(it, rotation, flipX) }
        if (reverse) transformed = transformed.reversed()

        val checkpoints = buildMap {
            CHECKPOINT_STOPS.forEachIndexed { index, pathPos ->
                put(transformed[pathPos], index + 1)
            }
        }

        return ZipPuzzle(
            gridSize = GRID_SIZE,
            checkpoints = checkpoints,
            maxCheckpoint = CHECKPOINT_STOPS.size,
            solutionPath = transformed
        )
    }

    fun initialPath(puzzle: ZipPuzzle): List<Int> {
        val startCell = puzzle.checkpoints.entries.firstOrNull { it.value == 1 }?.key ?: 0
        return listOf(startCell)
    }

    fun nextExpectedCheckpoint(puzzle: ZipPuzzle, path: List<Int>): Int {
        var highest = 0
        for (cell in path) {
            val cp = puzzle.checkpoints[cell]
            if (cp != null && cp > highest) highest = cp
        }
        return highest + 1
    }

    fun stepPath(puzzle: ZipPuzzle, path: List<Int>, targetCell: Int): List<Int> {
        if (path.isEmpty() || targetCell !in 0 until (puzzle.gridSize * puzzle.gridSize)) {
            return path
        }

        val existingIdx = path.indexOf(targetCell)
        if (existingIdx != -1) {
            return if (existingIdx == path.lastIndex) path else path.subList(0, existingIdx + 1).toList()
        }

        val head = path.last()
        if (!areAdjacent(head, targetCell, puzzle.gridSize)) return path

        val checkpoint = puzzle.checkpoints[targetCell]
        if (checkpoint != null && checkpoint != nextExpectedCheckpoint(puzzle, path)) {
            return path
        }

        return path + targetCell
    }

    fun isSolved(puzzle: ZipPuzzle, path: List<Int>): Boolean {
        val totalCells = puzzle.gridSize * puzzle.gridSize
        if (path.size != totalCells) return false
        return puzzle.checkpoints[path.last()] == puzzle.maxCheckpoint
    }

    private fun areAdjacent(a: Int, b: Int, gridSize: Int): Boolean {
        val rowDiff = abs((a / gridSize) - (b / gridSize))
        val colDiff = abs((a % gridSize) - (b % gridSize))
        return rowDiff + colDiff == 1
    }

    private fun transformIndex(idx: Int, rotation: Int, flipX: Boolean): Int {
        var r = idx / GRID_SIZE
        var c = idx % GRID_SIZE
        if (flipX) c = (GRID_SIZE - 1) - c
        repeat(rotation) {
            val nextR = c
            val nextC = (GRID_SIZE - 1) - r
            r = nextR
            c = nextC
        }
        return r * GRID_SIZE + c
    }
}
