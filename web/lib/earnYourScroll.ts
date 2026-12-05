export type GameChoice = "normal" | "study";

export interface DailyQuotaSnapshot {
  dateKey: string;
  normalGamesPlayed: number;
  studyGamesPlayed: number;
  reelsSecondsRemaining: number;
  studyLockUntilEpochMs: number;
}

export interface StudyQuestion {
  id: string;
  subject: string;
  question: string;
  options: [string, string, string, string];
  correctIndex: 0 | 1 | 2 | 3;
}

export const RULES = {
  maxGamesPerDay: 6,
  minStudyGamesPerDay: 3,
  maxNormalGamesPerDay: 3,
  earnedReelsMinutesPerGame: 5,
  earnedReelsSecondsPerGame: 5 * 60,
  studyLockMinutes: 25,
  studyLockDurationMs: 25 * 60 * 1000,
  normalPuzzleLimitSeconds: 2 * 60,
  studyPassPercent: 70,
} as const;

export const SOLVED_BOARD = [1, 2, 3, 4, 5, 6, 7, 8, 0];

export function todayDateKey(now = new Date()): string {
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, "0");
  const d = String(now.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

export function createInitialSnapshot(dateKey = todayDateKey()): DailyQuotaSnapshot {
  return {
    dateKey,
    normalGamesPlayed: 0,
    studyGamesPlayed: 0,
    reelsSecondsRemaining: 0,
    studyLockUntilEpochMs: 0,
  };
}

export function normalizeForDate(
  snapshot: DailyQuotaSnapshot,
  dateKey = todayDateKey()
): DailyQuotaSnapshot {
  return snapshot.dateKey === dateKey ? snapshot : createInitialSnapshot(dateKey);
}

export function studyLockSecondsRemaining(
  snapshot: DailyQuotaSnapshot,
  nowMs = Date.now()
): number {
  const diff = Math.max(0, snapshot.studyLockUntilEpochMs - nowMs);
  return Math.ceil(diff / 1000);
}

export function isStudyLocked(snapshot: DailyQuotaSnapshot, nowMs = Date.now()): boolean {
  return studyLockSecondsRemaining(snapshot, nowMs) > 0;
}

export function canPlayNormalGame(snapshot: DailyQuotaSnapshot, nowMs = Date.now()): boolean {
  const total = snapshot.normalGamesPlayed + snapshot.studyGamesPlayed;
  return (
    !isStudyLocked(snapshot, nowMs) &&
    total < RULES.maxGamesPerDay &&
    snapshot.normalGamesPlayed < RULES.maxNormalGamesPerDay
  );
}

export function canPlayStudyGame(snapshot: DailyQuotaSnapshot, nowMs = Date.now()): boolean {
  const total = snapshot.normalGamesPlayed + snapshot.studyGamesPlayed;
  return !isStudyLocked(snapshot, nowMs) && total < RULES.maxGamesPerDay;
}

export function recordGameCompleted(
  snapshot: DailyQuotaSnapshot,
  choice: GameChoice,
  nowMs = Date.now(),
  dateKey = todayDateKey()
): DailyQuotaSnapshot {
  const current = normalizeForDate(snapshot, dateKey);
  const allowed =
    choice === "normal"
      ? canPlayNormalGame(current, nowMs)
      : canPlayStudyGame(current, nowMs);
  if (!allowed) return current;

  return {
    ...current,
    normalGamesPlayed:
      choice === "normal" ? current.normalGamesPlayed + 1 : current.normalGamesPlayed,
    studyGamesPlayed:
      choice === "study" ? current.studyGamesPlayed + 1 : current.studyGamesPlayed,
    reelsSecondsRemaining: current.reelsSecondsRemaining + RULES.earnedReelsSecondsPerGame,
    studyLockUntilEpochMs: nowMs + RULES.studyLockDurationMs,
  };
}

export function formatMmSs(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const mins = String(Math.floor(safe / 60)).padStart(2, "0");
  const secs = String(safe % 60).padStart(2, "0");
  return `${mins}:${secs}`;
}

export function createShuffledPuzzle(steps = 16): number[] {
  const board = [...SOLVED_BOARD];
  let empty = board.indexOf(0);
  let prev = -1;

  for (let i = 0; i < steps; i++) {
    const neighbors = getAdjacentIndices(empty).filter((idx) => idx !== prev);
    const next = neighbors[Math.floor(Math.random() * neighbors.length)];
    board[empty] = board[next];
    board[next] = 0;
    prev = empty;
    empty = next;
  }

  if (isPuzzleSolved(board)) {
    const fallback = getAdjacentIndices(empty)[0];
    board[empty] = board[fallback];
    board[fallback] = 0;
  }
  return board;
}

export function canMoveTile(board: number[], tileIndex: number): boolean {
  const empty = board.indexOf(0);
  if (empty === -1 || tileIndex === empty) return false;
  const rowDiff = Math.abs(Math.floor(tileIndex / 3) - Math.floor(empty / 3));
  const colDiff = Math.abs((tileIndex % 3) - (empty % 3));
  return rowDiff + colDiff === 1;
}

export function movePuzzleTile(board: number[], tileIndex: number): number[] {
  if (!canMoveTile(board, tileIndex)) return board;
  const empty = board.indexOf(0);
  const next = [...board];
  next[empty] = next[tileIndex];
  next[tileIndex] = 0;
  return next;
}

export function isPuzzleSolved(board: number[]): boolean {
  return board.every((v, idx) => v === SOLVED_BOARD[idx]);
}

function getAdjacentIndices(index: number, gridSize = 3): number[] {
  const row = Math.floor(index / gridSize);
  const col = index % gridSize;
  const out: number[] = [];
  if (row > 0) out.push((row - 1) * gridSize + col);
  if (row < gridSize - 1) out.push((row + 1) * gridSize + col);
  if (col > 0) out.push(row * gridSize + (col - 1));
  if (col < gridSize - 1) out.push(row * gridSize + (col + 1));
  return out;
}

export interface ZipPuzzle {
  gridSize: number;
  checkpoints: Record<number, number>; // cellIndex -> checkpointNumber (1..maxCheckpoint)
  maxCheckpoint: number;
  solutionPath: number[];
}

const ZIP_BASE_PATHS: number[][] = [
  [0, 1, 2, 3, 7, 6, 5, 4, 8, 9, 10, 11, 15, 14, 13, 12],
  [0, 1, 2, 3, 7, 11, 15, 14, 13, 12, 8, 4, 5, 6, 10, 9],
  [0, 4, 8, 12, 13, 9, 5, 1, 2, 3, 7, 6, 10, 11, 15, 14],
  [1, 0, 4, 5, 9, 8, 12, 13, 14, 15, 11, 10, 6, 2, 3, 7],
];

function transform4x4Index(idx: number, rotation: number, flipX: boolean): number {
  let r = Math.floor(idx / 4);
  let c = idx % 4;
  if (flipX) c = 3 - c;
  for (let i = 0; i < rotation; i++) {
    const nextR = c;
    const nextC = 3 - r;
    r = nextR;
    c = nextC;
  }
  return r * 4 + c;
}

export function createZipPuzzle(seed?: number): ZipPuzzle {
  const gridSize = 4;
  const rand = (max: number) =>
    seed !== undefined ? Math.abs(seed * 31 + max) % max : Math.floor(Math.random() * max);

  const base = ZIP_BASE_PATHS[rand(ZIP_BASE_PATHS.length)];
  const rotation = seed !== undefined ? Math.abs(seed) % 4 : Math.floor(Math.random() * 4);
  const flipX = seed !== undefined ? seed % 2 === 1 : Math.random() < 0.5;
  const reverse = seed !== undefined ? Math.floor(seed / 2) % 2 === 1 : Math.random() < 0.5;

  let transformed = base.map((idx) => transform4x4Index(idx, rotation, flipX));
  if (reverse) transformed = [...transformed].reverse();

  const checkpointStops = [0, 4, 9, 12, 15];
  const checkpoints: Record<number, number> = {};
  checkpointStops.forEach((pathIdx, i) => {
    checkpoints[transformed[pathIdx]] = i + 1;
  });

  return {
    gridSize,
    checkpoints,
    maxCheckpoint: checkpointStops.length,
    solutionPath: transformed,
  };
}

export function createInitialZipPath(puzzle: ZipPuzzle): number[] {
  const startCell = Object.entries(puzzle.checkpoints).find(([, num]) => num === 1)?.[0];
  return startCell !== undefined ? [Number(startCell)] : [0];
}

export function nextExpectedZipCheckpoint(puzzle: ZipPuzzle, path: number[]): number {
  let highestVisited = 0;
  for (const cell of path) {
    const cp = puzzle.checkpoints[cell];
    if (cp !== undefined && cp > highestVisited) {
      highestVisited = cp;
    }
  }
  return highestVisited + 1;
}

export function stepZipPath(puzzle: ZipPuzzle, path: number[], targetCell: number): number[] {
  if (path.length === 0) return path;

  // Tapping an earlier cell in the active path rewinds cleanly to that cell.
  const existingIdx = path.indexOf(targetCell);
  if (existingIdx !== -1) {
    if (existingIdx === path.length - 1) return path;
    return path.slice(0, existingIdx + 1);
  }

  const head = path[path.length - 1];
  const neighbors = getAdjacentIndices(head, puzzle.gridSize);
  if (!neighbors.includes(targetCell)) return path;

  const cp = puzzle.checkpoints[targetCell];
  if (cp !== undefined && cp !== nextExpectedZipCheckpoint(puzzle, path)) {
    return path;
  }

  return [...path, targetCell];
}

export function isZipSolved(puzzle: ZipPuzzle, path: number[]): boolean {
  const totalCells = puzzle.gridSize * puzzle.gridSize;
  if (path.length !== totalCells) return false;
  const lastCell = path[path.length - 1];
  return puzzle.checkpoints[lastCell] === puzzle.maxCheckpoint;
}

export function evaluateStudyQuiz(
  questions: StudyQuestion[],
  selectedIndices: Record<string, number>
): { correctCount: number; totalCount: number; scorePercent: number; passed: boolean } {
  if (questions.length === 0) {
    return { correctCount: 0, totalCount: 0, scorePercent: 0, passed: false };
  }
  const correctCount = questions.filter((q) => selectedIndices[q.id] === q.correctIndex).length;
  const totalCount = questions.length;
  const scorePercent = Math.floor((correctCount * 100) / totalCount);
  const passed = correctCount * 100 >= totalCount * RULES.studyPassPercent;
  return { correctCount, totalCount, scorePercent, passed };
}

export const STARTER_QUESTIONS: StudyQuestion[] = [
  {
    id: "starter-1",
    subject: "Study Skills",
    question: "How long is one standard Pomodoro focus block?",
    options: ["10 min", "25 min", "45 min", "90 min"],
    correctIndex: 1,
  },
  {
    id: "starter-2",
    subject: "Kotlin",
    question: "Which keyword declares a read-only (immutable) variable in Kotlin?",
    options: ["var", "let", "val", "const"],
    correctIndex: 2,
  },
  {
    id: "starter-3",
    subject: "CS Basics",
    question: "What decimal value is equal to the binary number 1010?",
    options: ["8", "10", "12", "14"],
    correctIndex: 1,
  },
  {
    id: "starter-4",
    subject: "Science",
    question: "Which is the largest organ of the human body?",
    options: ["Heart", "Liver", "Skin", "Lungs"],
    correctIndex: 2,
  },
  {
    id: "starter-5",
    subject: "Web",
    question: "What does HTTP status code 404 indicate?",
    options: ["OK", "Unauthorized", "Not Found", "Server Error"],
    correctIndex: 2,
  },
];
