package com.earnyourscroll.app.domain

import kotlin.math.abs
import kotlin.random.Random

/**
 * Pure Kotlin 3x3 sliding number puzzle engine (2-minute Normal Game).
 * Generating puzzles via legal random moves from [SOLVED_BOARD] guarantees solvability.
 */
object SlidingPuzzleEngine {
    val SOLVED_BOARD: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7, 8, 0)
    private const val GRID_SIZE = 3

    fun createShuffledBoard(
        shuffleSteps: Int = 18,
        random: Random = Random.Default
    ): List<Int> {
        val board = SOLVED_BOARD.toMutableList()
        var emptyIndex = board.indexOf(0)
        var previousEmptyIndex = -1

        repeat(shuffleSteps.coerceAtLeast(4)) {
            val neighbors = adjacentIndices(emptyIndex).filter { it != previousEmptyIndex }
            val nextIndex = neighbors[random.nextInt(neighbors.size)]
            board[emptyIndex] = board[nextIndex]
            board[nextIndex] = 0
            previousEmptyIndex = emptyIndex
            emptyIndex = nextIndex
        }

        if (board == SOLVED_BOARD) {
            val fallbackNeighbor = adjacentIndices(emptyIndex).first()
            board[emptyIndex] = board[fallbackNeighbor]
            board[fallbackNeighbor] = 0
        }
        return board.toList()
    }

    fun canMoveTile(board: List<Int>, tileIndex: Int): Boolean {
        if (board.size != 9 || tileIndex !in 0..8) return false
        val emptyIndex = board.indexOf(0)
        if (emptyIndex == -1 || tileIndex == emptyIndex) return false
        val rowDiff = abs((tileIndex / GRID_SIZE) - (emptyIndex / GRID_SIZE))
        val colDiff = abs((tileIndex % GRID_SIZE) - (emptyIndex % GRID_SIZE))
        return rowDiff + colDiff == 1
    }

    fun moveTile(board: List<Int>, tileIndex: Int): List<Int> {
        if (!canMoveTile(board, tileIndex)) return board
        val emptyIndex = board.indexOf(0)
        val updated = board.toMutableList()
        updated[emptyIndex] = updated[tileIndex]
        updated[tileIndex] = 0
        return updated.toList()
    }

    fun isSolved(board: List<Int>): Boolean = board == SOLVED_BOARD

    private fun adjacentIndices(index: Int): List<Int> {
        val row = index / GRID_SIZE
        val col = index % GRID_SIZE
        val result = mutableListOf<Int>()
        if (row > 0) result.add((row - 1) * GRID_SIZE + col)
        if (row < GRID_SIZE - 1) result.add((row + 1) * GRID_SIZE + col)
        if (col > 0) result.add(row * GRID_SIZE + (col - 1))
        if (col < GRID_SIZE - 1) result.add(row * GRID_SIZE + (col + 1))
        return result
    }
}
