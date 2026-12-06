import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import {
  getUserIdFromRequest,
  isValidCorrectIndex,
  jsonError,
  parseJsonBody,
} from "./apiHelpers.ts";
import { BackendStore } from "./backendStore.ts";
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

test("BackendStore persists state, custom MCQs, and blocked apps across instances", async () => {
  const tempDb = path.join(os.tmpdir(), `eys-test-${Date.now()}.json`);
  try {
    const store1 = new BackendStore(tempDb);
    const apps = await store1.listApps("student-1");
    assert.equal(apps.length, 2);

    await store1.toggleApp(apps[0].id, false, "student-1");
    const createdQ = await store1.createQuestion({
      userId: "student-1",
      subject: "Physics",
      question: "SI unit of force?",
      options: ["Joule", "Newton", "Watt", "Pascal"],
      correctIndex: 1,
    });
    const completedState = await store1.completeGame("student-1", "study", 1_000_000);
    assert.equal(completedState.studyGamesPlayed, 1);
    assert.equal(completedState.reelsSecondsRemaining, 300);

    // Reload from disk in a fresh BackendStore instance
    const store2 = new BackendStore(tempDb);
    const reloadedApps = await store2.listApps("student-1");
    assert.equal(reloadedApps[0].isBlocked, false);

    const reloadedQuestions = await store2.listQuestions("student-1");
    assert.ok(reloadedQuestions.some((q) => q.id === createdQ.id));

    const deleted = await store2.deleteQuestion(createdQ.id, "student-1");
    assert.equal(deleted, true);

    const deltaState = await store2.adjustStateDeltas("student-2", 10, 3, 1_000_000);
    assert.equal(deltaState.reelsSecondsRemaining, 420);
    const reset = await store2.resetState("student-2", 1_000_000);
    assert.equal(reset.reelsSecondsRemaining, 0);

    const upserted = await store2.upsertApp({
      userId: "student-1",
      packageName: "com.zhiliaoapp.musically",
      appName: "TikTok",
    });
    assert.equal(upserted.isBlocked, true);
    assert.equal(await store2.deleteApp(upserted.id, "student-1"), true);
  } finally {
    if (fs.existsSync(tempDb)) fs.unlinkSync(tempDb);
  }
});

test("apiHelpers validate JSON bodies, userId extraction, and correctIndex", async () => {
  const validReq = new Request("http://localhost/api/state?userId=alice", {
    method: "POST",
    body: JSON.stringify({ userId: "bob", action: "reset" }),
  });
  const parsed = await parseJsonBody(validReq);
  assert.deepEqual(parsed, { userId: "bob", action: "reset" });
  assert.equal(getUserIdFromRequest(validReq, parsed), "alice");

  const bodyOnlyReq = new Request("http://localhost/api/state", {
    method: "POST",
    body: JSON.stringify({ userId: "bob" }),
  });
  const bodyParsed = await parseJsonBody(bodyOnlyReq);
  assert.equal(getUserIdFromRequest(bodyOnlyReq, bodyParsed), "bob");

  const badReq = new Request("http://localhost/api/state", {
    method: "POST",
    body: "not-json",
  });
  assert.equal(await parseJsonBody(badReq), null);

  assert.equal(isValidCorrectIndex(0), true);
  assert.equal(isValidCorrectIndex(3), true);
  assert.equal(isValidCorrectIndex(4), false);
  assert.equal(isValidCorrectIndex("1"), false);

  const errRes = jsonError("Bad input", 422);
  assert.equal(errRes.status, 422);
  assert.deepEqual(await errRes.json(), { error: "Bad input" });
});
