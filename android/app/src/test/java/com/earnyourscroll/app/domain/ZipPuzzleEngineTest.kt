package com.earnyourscroll.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ZipPuzzleEngineTest {

    @Test
    fun `enforces sequential checkpoints, supports rewind, and solves along solutionPath`() {
        val random = Random(99)
        repeat(8) {
            val puzzle = ZipPuzzleEngine.createPuzzle(random)
            var path = ZipPuzzleEngine.initialPath(puzzle)
            assertEquals(1, path.size)
            assertFalse(ZipPuzzleEngine.isSolved(puzzle, path))

            val cp2 = puzzle.checkpoints.entries.first { it.value == 2 }.key
            assertEquals(1, ZipPuzzleEngine.stepPath(puzzle, path, cp2).size)

            for (i in 1 until puzzle.solutionPath.size) {
                path = ZipPuzzleEngine.stepPath(puzzle, path, puzzle.solutionPath[i])
            }
            assertEquals(16, path.size)
            assertTrue(ZipPuzzleEngine.isSolved(puzzle, path))

            val rewound = ZipPuzzleEngine.stepPath(puzzle, path, path[3])
            assertEquals(4, rewound.size)
            assertFalse(ZipPuzzleEngine.isSolved(puzzle, rewound))
        }
    }
}
