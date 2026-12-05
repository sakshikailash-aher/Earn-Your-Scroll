import assert from "node:assert/strict";
import test from "node:test";
import {
  canPlayNormalGame,
  canPlayStudyGame,
  createInitialSnapshot,
  createInitialZipPath,
  createZipPuzzle,
  evaluateStudyQuiz,
  isPuzzleSolved,
  isZipSolved,
  movePuzzleTile,
  recordGameCompleted,
  RULES,
  STARTER_QUESTIONS,
  stepZipPath,
  studyLockSecondsRemaining,
} from "./earnYourScroll.ts";

test("daily quota starts at 0 and awards 5 min reels + 25 min study lock per game", () => {
  const start = createInitialSnapshot("2026-12-05");
  assert.equal(start.reelsSecondsRemaining, 0);

  const now = 1_000_000;
  const after = recordGameCompleted(start, "study", now, "2026-12-05");
  assert.equal(after.studyGamesPlayed, 1);
  assert.equal(after.reelsSecondsRemaining, 300);
  assert.equal(studyLockSecondsRemaining(after, now + 1000), 25 * 60 - 1);
  assert.equal(canPlayNormalGame(after, now + 1000), false);
  assert.equal(canPlayStudyGame(after, now + 1000), false);
});

test("enforces min 3 study games by capping normal games at 3 of 6", () => {
  let state = createInitialSnapshot("2026-12-05");
  let clock = 10_000;
  const step = RULES.studyLockDurationMs + 1000;

  for (let i = 0; i < 3; i++) {
    state = recordGameCompleted(state, "normal", clock, "2026-12-05");
    clock += step;
  }

  assert.equal(state.normalGamesPlayed, 3);
  assert.equal(canPlayNormalGame(state, clock), false);
  assert.equal(canPlayStudyGame(state, clock), true);
});

test("sliding puzzle moves adjacent tile and detects solved state", () => {
  const almost = [1, 2, 3, 4, 5, 6, 7, 0, 8];
  assert.equal(isPuzzleSolved(almost), false);
  const solved = movePuzzleTile(almost, 8);
  assert.equal(isPuzzleSolved(solved), true);
});

test("study quiz requires at least 70 percent accuracy", () => {
  const five = STARTER_QUESTIONS.slice(0, 5);
  const threeCorrect = Object.fromEntries(
    five.map((q, idx) => [q.id, idx < 3 ? q.correctIndex : (q.correctIndex + 1) % 4])
  );
  assert.equal(evaluateStudyQuiz(five, threeCorrect).passed, false);

  const fourCorrect = Object.fromEntries(
    five.map((q, idx) => [q.id, idx < 4 ? q.correctIndex : (q.correctIndex + 1) % 4])
  );
  assert.equal(evaluateStudyQuiz(five, fourCorrect).passed, true);
});

test("zip puzzle enforces sequential checkpoints, allows rewind, and solves along solutionPath", () => {
  for (let seed = 0; seed < 8; seed++) {
    const puzzle = createZipPuzzle(seed);
    let path = createInitialZipPath(puzzle);
    assert.equal(path.length, 1);
    assert.equal(isZipSolved(puzzle, path), false);

    // Jumping directly to checkpoint 2 without stepping adjacently is ignored.
    const cp2Cell = Number(
      Object.entries(puzzle.checkpoints).find(([, num]) => num === 2)?.[0]
    );
    assert.equal(stepZipPath(puzzle, path, cp2Cell).length, 1);

    // Stepping through the full solution path solves the puzzle.
    for (let i = 1; i < puzzle.solutionPath.length; i++) {
      path = stepZipPath(puzzle, path, puzzle.solutionPath[i]);
    }
    assert.equal(path.length, 16);
    assert.equal(isZipSolved(puzzle, path), true);

    // Tapping an earlier cell rewinds the path cleanly.
    const rewound = stepZipPath(puzzle, path, path[3]);
    assert.equal(rewound.length, 4);
    assert.equal(isZipSolved(puzzle, rewound), false);
  }
});
