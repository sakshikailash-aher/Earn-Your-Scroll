package com.earnyourscroll.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SlidingPuzzleEngineTest {

    @Test
    fun `shuffled board contains tiles 0 to 8 and is not already solved`() {
        val board = SlidingPuzzleEngine.createShuffledBoard(shuffleSteps = 14, random = Random(42))

        assertEquals(9, board.size)
        assertEquals((0..8).toSet(), board.toSet())
        assertNotEquals(SlidingPuzzleEngine.SOLVED_BOARD, board)
    }

    @Test
    fun `only tiles adjacent to empty slot can move and solving is detected`() {
        // One move away from solved: 0 at index 7, 8 at index 8.
        val almostSolved = listOf(1, 2, 3, 4, 5, 6, 7, 0, 8)
        assertFalse(SlidingPuzzleEngine.isSolved(almostSolved))
        assertFalse(SlidingPuzzleEngine.canMoveTile(almostSolved, 0))
        assertTrue(SlidingPuzzleEngine.canMoveTile(almostSolved, 8))

        val solved = SlidingPuzzleEngine.moveTile(almostSolved, 8)
        assertTrue(SlidingPuzzleEngine.isSolved(solved))
    }
}
