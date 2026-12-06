"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import {
  canMoveTile,
  canPlayNormalGame,
  canPlayStudyGame,
  createInitialSnapshot,
  createInitialZipPath,
  createShuffledPuzzle,
  createZipPuzzle,
  DailyQuotaSnapshot,
  evaluateStudyQuiz,
  formatMmSs,
  isPuzzleSolved,
  isZipSolved,
  movePuzzleTile,
  nextExpectedZipCheckpoint,
  normalizeForDate,
  recordGameCompleted,
  RULES,
  STARTER_QUESTIONS,
  stepZipPath,
  StudyQuestion,
  studyLockSecondsRemaining,
  ZipPuzzle,
} from "@/lib/earnYourScroll";

type ActiveView = "dashboard" | "normal_game" | "study_game" | "question_bank";
type SimulatedApp = "Instagram" | "YouTube";

interface BlockedAppItem {
  id: string;
  packageName: string;
  appName: string;
  isBlocked: boolean;
}

const STORAGE_STATE_KEY = "eys_quota_state_v1";
const STORAGE_QUESTIONS_KEY = "eys_study_questions_v1";

export function EarnYourScrollDashboard() {
  const [snapshot, setSnapshot] = useState<DailyQuotaSnapshot>(() => createInitialSnapshot());
  const [questions, setQuestions] = useState<StudyQuestion[]>(STARTER_QUESTIONS);
  const [blockedApps, setBlockedApps] = useState<BlockedAppItem[]>([]);
  const [backendSynced, setBackendSynced] = useState<boolean | null>(null);
  const [nowMs, setNowMs] = useState<number>(() => Date.now());
  const [view, setView] = useState<ActiveView>("dashboard");
  const [simulatedOverlayApp, setSimulatedOverlayApp] = useState<SimulatedApp | null>(null);

  useEffect(() => {
    try {
      const savedState = localStorage.getItem(STORAGE_STATE_KEY);
      if (savedState) {
        const parsed = JSON.parse(savedState) as DailyQuotaSnapshot;
        setSnapshot(normalizeForDate(parsed));
      }
      const savedQuestions = localStorage.getItem(STORAGE_QUESTIONS_KEY);
      if (savedQuestions) {
        const parsedQ = JSON.parse(savedQuestions) as StudyQuestion[];
        if (Array.isArray(parsedQ)) setQuestions(parsedQ);
      }
    } catch {
      // Ignore malformed localStorage entries
    }

    let cancelled = false;
    async function hydrateFromBackend() {
      try {
        const [stateRes, questionsRes, appsRes] = await Promise.all([
          fetch("/api/state"),
          fetch("/api/questions"),
          fetch("/api/apps"),
        ]);
        if (!stateRes.ok || !questionsRes.ok || !appsRes.ok) {
          if (!cancelled) setBackendSynced(false);
          return;
        }
        const [stateData, questionsData, appsData] = await Promise.all([
          stateRes.json() as Promise<DailyQuotaSnapshot>,
          questionsRes.json() as Promise<StudyQuestion[]>,
          appsRes.json() as Promise<BlockedAppItem[]>,
        ]);
        if (cancelled) return;
        setSnapshot(normalizeForDate(stateData));
        if (Array.isArray(questionsData)) setQuestions(questionsData);
        if (Array.isArray(appsData)) setBlockedApps(appsData);
        setBackendSynced(true);
      } catch {
        if (!cancelled) setBackendSynced(false);
      }
    }

    void hydrateFromBackend();
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_STATE_KEY, JSON.stringify(snapshot));
    } catch {
      // Ignore storage quota errors
    }
  }, [snapshot]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_QUESTIONS_KEY, JSON.stringify(questions));
    } catch {
      // Ignore storage quota errors
    }
  }, [questions]);

  useEffect(() => {
    const timer = setInterval(() => {
      setNowMs(Date.now());
    }, 1000);
    return () => clearInterval(timer);
  }, []);

  const normalized = useMemo(() => normalizeForDate(snapshot), [snapshot]);
  const lockSeconds = studyLockSecondsRemaining(normalized, nowMs);
  const locked = lockSeconds > 0;
  const totalGames = normalized.normalGamesPlayed + normalized.studyGamesPlayed;
  const canNormal = canPlayNormalGame(normalized, nowMs);
  const canStudy = canPlayStudyGame(normalized, nowMs);

  function handleGameWon(choice: "normal" | "study") {
    const now = Date.now();
    setSnapshot((prev) => recordGameCompleted(prev, choice, now));
    setNowMs(now);

    void fetch("/api/state", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ action: "complete_game", choice }),
    })
      .then(async (res) => {
        if (!res.ok) return;
        const updated = (await res.json()) as DailyQuotaSnapshot;
        setSnapshot(normalizeForDate(updated));
        setBackendSynced(true);
      })
      .catch(() => setBackendSynced(false));
  }

  function handleAddQuestion(q: StudyQuestion) {
    setQuestions((prev) => [q, ...prev]);

    void fetch("/api/questions", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        subject: q.subject,
        question: q.question,
        options: q.options,
        correctIndex: q.correctIndex,
      }),
    })
      .then(async (res) => {
        if (!res.ok) return;
        const created = (await res.json()) as StudyQuestion;
        setQuestions((prev) => prev.map((item) => (item.id === q.id ? created : item)));
        setBackendSynced(true);
      })
      .catch(() => setBackendSynced(false));
  }

  function handleDeleteQuestion(id: string) {
    setQuestions((prev) => prev.filter((item) => item.id !== id));

    void fetch(`/api/questions?id=${encodeURIComponent(id)}`, {
      method: "DELETE",
    })
      .then((res) => {
        if (res.ok) setBackendSynced(true);
      })
      .catch(() => setBackendSynced(false));
  }

  function handleResetStarters() {
    void fetch("/api/questions", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ action: "restore_starters" }),
    })
      .then(async (res) => {
        if (!res.ok) {
          setQuestions(STARTER_QUESTIONS);
          return;
        }
        const restored = (await res.json()) as StudyQuestion[];
        if (Array.isArray(restored)) setQuestions(restored);
        setBackendSynced(true);
      })
      .catch(() => {
        setQuestions(STARTER_QUESTIONS);
        setBackendSynced(false);
      });
  }

  function handleToggleApp(app: BlockedAppItem) {
    const nextBlocked = !app.isBlocked;
    setBlockedApps((prev) =>
      prev.map((item) => (item.id === app.id ? { ...item, isBlocked: nextBlocked } : item))
    );

    void fetch("/api/apps", {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ id: app.id, isBlocked: nextBlocked }),
    })
      .then(async (res) => {
        if (!res.ok) return;
        const updated = (await res.json()) as BlockedAppItem;
        setBlockedApps((prev) =>
          prev.map((item) => (item.id === updated.id ? updated : item))
        );
        setBackendSynced(true);
      })
      .catch(() => setBackendSynced(false));
  }

  return (
    <main className="min-h-screen bg-slate-950 text-slate-100">
      <div className="mx-auto flex max-w-5xl flex-col gap-6 px-5 py-8">
        {/* Header */}
        <header className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-800 pb-6">
          <div>
            <Link
              href="/"
              className="inline-block text-xs font-semibold text-indigo-400 hover:text-indigo-300"
            >
              &lt;- Back to Landing Page
            </Link>
            <p className="mt-1 text-xs font-semibold uppercase tracking-widest text-slate-400">
              Earn Your Scroll • Interactive Simulator &amp; MCQ Manager
            </p>
            <h1 className="mt-1 text-3xl font-extrabold tracking-tight text-white">
              Earn Your Scroll, Then Focus
            </h1>
            <p className="mt-1 text-sm text-slate-400">
              Starts at 0 min daily • 1 game = 5 min reels • Max 6 games/day (min 3 study) • 25-min study lock after each game
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => setSimulatedOverlayApp("Instagram")}
              className="rounded-xl bg-gradient-to-r from-pink-600 to-purple-600 px-4 py-2.5 text-sm font-semibold text-white shadow hover:opacity-90"
            >
              Simulate Instagram Open
            </button>
            <button
              type="button"
              onClick={() => setSimulatedOverlayApp("YouTube")}
              className="rounded-xl bg-red-600 px-4 py-2.5 text-sm font-semibold text-white shadow hover:bg-red-500"
            >
              Simulate YouTube Open
            </button>
          </div>
        </header>

        {/* Navigation Pills */}
        <nav className="flex flex-wrap gap-2">
          {(
            [
              ["dashboard", "Dashboard"],
              ["normal_game", "Normal Game (2m Puzzle)"],
              ["study_game", "Study Game (MCQ >= 70%)"],
              ["question_bank", `My Study MCQs (${questions.length})`],
            ] as const
          ).map(([key, label]) => (
            <button
              key={key}
              type="button"
              onClick={() => setView(key)}
              className={`rounded-lg px-4 py-2 text-sm font-semibold transition ${
                view === key
                  ? "bg-indigo-600 text-white"
                  : "bg-slate-900 text-slate-300 hover:bg-slate-800"
              }`}
            >
              {label}
            </button>
          ))}
        </nav>

        {/* 25-Min Study Cooldown Banner */}
        {locked && (
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-amber-500/40 bg-amber-950/50 px-5 py-4">
            <div>
              <p className="text-sm font-bold uppercase tracking-wide text-amber-300">
                Study for 25 minutes
              </p>
              <p className="text-sm text-amber-100/80">
                Reels and the next game unlock once this study timer reaches zero.
              </p>
            </div>
            <div className="font-mono text-3xl font-black text-amber-300">
              {formatMmSs(lockSeconds)}
            </div>
          </div>
        )}

        {view === "dashboard" && (
          <section className="grid gap-5 md:grid-cols-2">
            {/* Balance Card */}
            <div className="rounded-2xl border border-slate-800 bg-slate-900 p-6">
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                Today&apos;s Reels Balance
              </p>
              <p className="mt-2 font-mono text-5xl font-black text-white">
                {formatMmSs(normalized.reelsSecondsRemaining)}
              </p>
              <div className="mt-4 grid grid-cols-3 gap-3 text-center">
                <div className="rounded-xl bg-slate-950 p-3">
                  <p className="text-xs text-slate-400">Total Games</p>
                  <p className="text-lg font-bold text-white">
                    {totalGames}/{RULES.maxGamesPerDay}
                  </p>
                </div>
                <div className="rounded-xl bg-slate-950 p-3">
                  <p className="text-xs text-slate-400">Study (Min 3)</p>
                  <p className="text-lg font-bold text-emerald-400">
                    {normalized.studyGamesPlayed}/{RULES.minStudyGamesPerDay}
                  </p>
                </div>
                <div className="rounded-xl bg-slate-950 p-3">
                  <p className="text-xs text-slate-400">Normal (Max 3)</p>
                  <p className="text-lg font-bold text-sky-400">
                    {normalized.normalGamesPlayed}/{RULES.maxNormalGamesPerDay}
                  </p>
                </div>
              </div>

              <div className="mt-5 flex flex-wrap gap-3">
                <button
                  type="button"
                  disabled={!canNormal}
                  onClick={() => setView("normal_game")}
                  className="flex-1 rounded-xl bg-sky-600 px-4 py-2.5 text-sm font-bold text-white disabled:cursor-not-allowed disabled:opacity-40"
                >
                  Play Normal Puzzle
                </button>
                <button
                  type="button"
                  disabled={!canStudy}
                  onClick={() => setView("study_game")}
                  className="flex-1 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-bold text-white disabled:cursor-not-allowed disabled:opacity-40"
                >
                  Play Study Quiz
                </button>
              </div>
            </div>

            {/* Android + Edge Info Card */}
            <div className="flex flex-col justify-between rounded-2xl border border-slate-800 bg-slate-900 p-6">
              <div>
                <div className="flex items-center justify-between gap-2">
                  <h2 className="text-lg font-bold text-white">
                    Android App &amp; Edge API Status
                  </h2>
                  <span
                    className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                      backendSynced === true
                        ? "bg-emerald-500/20 text-emerald-300"
                        : backendSynced === false
                          ? "bg-amber-500/20 text-amber-300"
                          : "bg-slate-800 text-slate-400"
                    }`}
                  >
                    {backendSynced === true
                      ? "API Connected"
                      : backendSynced === false
                        ? "Local Cache"
                        : "Syncing..."}
                  </span>
                </div>
                <p className="mt-2 text-sm leading-relaxed text-slate-300">
                  To enforce blocking over Instagram and YouTube on a physical Android phone, the
                  repository includes the native Kotlin + Jetpack Compose app in{" "}
                  <code className="rounded bg-slate-800 px-1.5 py-0.5 text-indigo-300">
                    android/
                  </code>{" "}
                  powered by{" "}
                  <code className="rounded bg-slate-800 px-1.5 py-0.5 text-indigo-300">
                    UsageStatsManager
                  </code>{" "}
                  and{" "}
                  <code className="rounded bg-slate-800 px-1.5 py-0.5 text-indigo-300">
                    SYSTEM_ALERT_WINDOW
                  </code>
                  .
                </p>

                {blockedApps.length > 0 && (
                  <div className="mt-4 flex flex-wrap gap-2">
                    {blockedApps.map((app) => (
                      <button
                        key={app.id}
                        type="button"
                        onClick={() => handleToggleApp(app)}
                        className={`rounded-lg border px-3 py-1.5 text-xs font-semibold transition ${
                          app.isBlocked
                            ? "border-rose-500/50 bg-rose-950/50 text-rose-200 hover:bg-rose-900/60"
                            : "border-slate-700 bg-slate-950 text-slate-400 hover:border-slate-600"
                        }`}
                      >
                        {app.appName}: {app.isBlocked ? "Blocked" : "Allowed"}
                      </button>
                    ))}
                  </div>
                )}
              </div>

              <div className="mt-5 flex flex-wrap gap-2 text-xs">
                {[
                  "/api/health",
                  "/api/rules",
                  "/api/state",
                  "/api/questions",
                  "/api/apps",
                ].map((endpoint) => (
                  <a
                    key={endpoint}
                    href={endpoint}
                    target="_blank"
                    rel="noreferrer"
                    className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 font-mono text-slate-300 hover:border-indigo-500"
                  >
                    GET {endpoint}
                  </a>
                ))}
              </div>
            </div>
          </section>
        )}

        {view === "normal_game" && (
          <NormalPuzzlePanel
            canPlay={canNormal}
            isLocked={locked}
            onWon={() => handleGameWon("normal")}
            onBack={() => setView("dashboard")}
          />
        )}

        {view === "study_game" && (
          <StudyQuizPanel
            questions={questions}
            canPlay={canStudy}
            isLocked={locked}
            onWon={() => handleGameWon("study")}
            onOpenBank={() => setView("question_bank")}
            onBack={() => setView("dashboard")}
          />
        )}

        {view === "question_bank" && (
          <QuestionBankPanel
            questions={questions}
            onAdd={handleAddQuestion}
            onDelete={handleDeleteQuestion}
            onResetStarters={handleResetStarters}
          />
        )}
      </div>

      {/* Simulated Full-Screen Overlay Modal */}
      {simulatedOverlayApp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/95 p-6 backdrop-blur">
          <div className="w-full max-w-md rounded-3xl border border-indigo-500/40 bg-slate-900 p-7 text-center shadow-2xl">
            <span className="inline-block rounded-full bg-indigo-500/20 px-4 py-1 text-xs font-bold uppercase tracking-wider text-indigo-300">
              {simulatedOverlayApp} Paused
            </span>

            {locked ? (
              <>
                <h2 className="mt-4 text-2xl font-black text-white">
                  Study for 25 minutes
                </h2>
                <p className="mt-3 font-mono text-5xl font-black text-amber-300">
                  {formatMmSs(lockSeconds)}
                </p>
                <p className="mt-3 text-sm text-slate-300">
                  {formatMmSs(normalized.reelsSecondsRemaining)} of reels time and the next game
                  will unlock after this timer finishes.
                </p>
              </>
            ) : totalGames >= RULES.maxGamesPerDay && normalized.reelsSecondsRemaining === 0 ? (
              <>
                <h2 className="mt-4 text-2xl font-black text-white">
                  Daily 30-Minute Limit Reached
                </h2>
                <p className="mt-2 text-sm text-slate-300">
                  You have completed all 6 games for today. Your balance resets to 0 minutes
                  tomorrow.
                </p>
              </>
            ) : normalized.reelsSecondsRemaining > 0 ? (
              <>
                <h2 className="mt-4 text-2xl font-black text-emerald-400">
                  Reels Unlocked!
                </h2>
                <p className="mt-2 text-sm text-slate-300">
                  You have {formatMmSs(normalized.reelsSecondsRemaining)} of scroll time remaining.
                </p>
              </>
            ) : (
              <>
                <h2 className="mt-4 text-3xl font-black text-white">Play a game first</h2>
                <p className="mt-2 text-sm text-slate-300">
                  Choose a game to earn 5 minutes of reels time.
                </p>
                <div className="mt-5 flex flex-col gap-3 text-left">
                  <button
                    type="button"
                    disabled={!canNormal}
                    onClick={() => {
                      setSimulatedOverlayApp(null);
                      setView("normal_game");
                    }}
                    className="rounded-xl border border-sky-500/40 bg-slate-800 p-4 hover:bg-slate-800/70 disabled:opacity-40"
                  >
                    <p className="font-bold text-white">Normal Game</p>
                    <p className="text-xs text-slate-400">
                      {canNormal
                        ? "2-min Zip or Sliding puzzle • +5 min reels"
                        : "3/3 Normal games used — play a Study game next"}
                    </p>
                  </button>
                  <button
                    type="button"
                    disabled={!canStudy}
                    onClick={() => {
                      setSimulatedOverlayApp(null);
                      setView("study_game");
                    }}
                    className="rounded-xl border border-emerald-500/40 bg-slate-800 p-4 hover:bg-slate-800/70 disabled:opacity-40"
                  >
                    <p className="font-bold text-white">Study Game</p>
                    <p className="text-xs text-slate-400">
                      Your MCQ quiz • 70% correct = +5 min reels
                    </p>
                  </button>
                </div>
              </>
            )}

            <button
              type="button"
              onClick={() => setSimulatedOverlayApp(null)}
              className="mt-6 w-full rounded-xl border border-slate-700 py-2.5 text-sm font-semibold text-slate-200 hover:bg-slate-800"
            >
              Return Home
            </button>
          </div>
        </div>
      )}
    </main>
  );
}

function NormalPuzzlePanel({
  canPlay,
  isLocked,
  onWon,
  onBack,
}: {
  canPlay: boolean;
  isLocked: boolean;
  onWon: () => void;
  onBack: () => void;
}) {
  const [mode, setMode] = useState<"zip" | "sliding">("zip");
  const [board, setBoard] = useState<number[]>(() => createShuffledPuzzle());
  const [zipPuzzle, setZipPuzzle] = useState<ZipPuzzle>(() => createZipPuzzle());
  const [zipPath, setZipPath] = useState<number[]>(() => createInitialZipPath(zipPuzzle));
  const [secondsLeft, setSecondsLeft] = useState<number>(RULES.normalPuzzleLimitSeconds);
  const [moves, setMoves] = useState(0);
  const [won, setWon] = useState(false);

  useEffect(() => {
    if (won || secondsLeft <= 0 || !canPlay) return;
    const t = setInterval(() => setSecondsLeft((s) => Math.max(0, s - 1)), 1000);
    return () => clearInterval(t);
  }, [won, secondsLeft, canPlay]);

  function resetPuzzle(nextMode: "zip" | "sliding" = mode) {
    setMode(nextMode);
    setBoard(createShuffledPuzzle());
    const freshZip = createZipPuzzle();
    setZipPuzzle(freshZip);
    setZipPath(createInitialZipPath(freshZip));
    setSecondsLeft(RULES.normalPuzzleLimitSeconds);
    setMoves(0);
    setWon(false);
  }

  if (!canPlay && !won) {
    return (
      <div className="rounded-2xl border border-slate-800 bg-slate-900 p-6">
        <p className="font-bold text-white">
          {isLocked
            ? "The 25-minute study timer is currently active."
            : "You have used all 3 Normal games or all 6 daily games."}
        </p>
        <button
          type="button"
          onClick={onBack}
          className="mt-4 rounded-xl bg-slate-800 px-4 py-2 text-sm font-semibold text-white"
        >
          Back to Dashboard
        </button>
      </div>
    );
  }

  const timedOut = !won && secondsLeft <= 0;
  const nextCheckpoint = nextExpectedZipCheckpoint(zipPuzzle, zipPath);

  return (
    <div className="mx-auto w-full max-w-md rounded-2xl border border-slate-800 bg-slate-900 p-6">
      <div className="flex items-center justify-between">
        <h2 className="text-xl font-bold text-white">
          {mode === "zip" ? "2-Min Zip Solve" : "2-Min Sliding Puzzle"}
        </h2>
        <span className="font-mono text-xl font-black text-sky-400">
          {formatMmSs(secondsLeft)}
        </span>
      </div>

      {/* Game Switcher */}
      <div className="mt-3 flex gap-2 rounded-xl bg-slate-950 p-1">
        <button
          type="button"
          disabled={won}
          onClick={() => resetPuzzle("zip")}
          className={`flex-1 rounded-lg py-1.5 text-xs font-bold transition ${
            mode === "zip" ? "bg-indigo-600 text-white" : "text-slate-400 hover:text-white"
          }`}
        >
          Zip Solve (4x4)
        </button>
        <button
          type="button"
          disabled={won}
          onClick={() => resetPuzzle("sliding")}
          className={`flex-1 rounded-lg py-1.5 text-xs font-bold transition ${
            mode === "sliding" ? "bg-sky-600 text-white" : "text-slate-400 hover:text-white"
          }`}
        >
          Sliding Puzzle (3x3)
        </button>
      </div>

      {mode === "zip" ? (
        <>
          <p className="mt-2 text-xs text-slate-400">
            Connect 1 to {zipPuzzle.maxCheckpoint} through all 16 cells ({zipPath.length}/16 filled
            • Next: {nextCheckpoint <= zipPuzzle.maxCheckpoint ? nextCheckpoint : "Done"})
          </p>

          <div className="mt-4 grid grid-cols-4 gap-2 rounded-2xl bg-slate-950 p-3">
            {Array.from({ length: zipPuzzle.gridSize * zipPuzzle.gridSize }, (_, idx) => {
              const pathPos = zipPath.indexOf(idx);
              const isInPath = pathPos !== -1;
              const isHead = pathPos === zipPath.length - 1;
              const checkpoint = zipPuzzle.checkpoints[idx];
              return (
                <button
                  key={idx}
                  type="button"
                  disabled={won || timedOut}
                  onClick={() => {
                    const nextPath = stepZipPath(zipPuzzle, zipPath, idx);
                    if (nextPath !== zipPath) {
                      setZipPath(nextPath);
                      if (isZipSolved(zipPuzzle, nextPath)) {
                        setWon(true);
                        onWon();
                      }
                    }
                  }}
                  className={`relative flex aspect-square items-center justify-center rounded-xl font-mono text-lg font-black transition ${
                    won && isInPath
                      ? "bg-emerald-600 text-white"
                      : isHead
                        ? "bg-amber-400 text-slate-950 ring-2 ring-amber-200"
                        : isInPath
                          ? "bg-indigo-600 text-white"
                          : checkpoint !== undefined
                            ? "border border-indigo-400/60 bg-slate-800 text-white hover:bg-slate-700"
                            : "bg-slate-900 text-slate-400 hover:bg-slate-800"
                  }`}
                >
                  {checkpoint !== undefined ? (
                    <span className="flex h-7 w-7 items-center justify-center rounded-full bg-slate-950/70 text-sm">
                      {checkpoint}
                    </span>
                  ) : isInPath ? (
                    <span className="text-xs opacity-70">{pathPos + 1}</span>
                  ) : (
                    ""
                  )}
                </button>
              );
            })}
          </div>
          {!won && !timedOut && zipPath.length > 1 && (
            <button
              type="button"
              onClick={() => setZipPath((prev) => prev.slice(0, -1))}
              className="mt-3 w-full rounded-lg border border-slate-700 py-1.5 text-xs font-semibold text-slate-300 hover:bg-slate-800"
            >
              Undo Last Step (or tap an earlier path cell)
            </button>
          )}
        </>
      ) : (
        <>
          <p className="mt-2 text-xs text-slate-400">
            Arrange tiles 1 to 8 in order • Moves: {moves}
          </p>

          <div className="mt-4 grid grid-cols-3 gap-2.5 rounded-2xl bg-slate-950 p-3">
            {board.map((tile, idx) => {
              const empty = tile === 0;
              const movable = !won && !timedOut && canMoveTile(board, idx);
              return (
                <button
                  key={idx}
                  type="button"
                  disabled={!movable}
                  onClick={() => {
                    const next = movePuzzleTile(board, idx);
                    if (next !== board) {
                      setBoard(next);
                      setMoves((m) => m + 1);
                      if (isPuzzleSolved(next)) {
                        setWon(true);
                        onWon();
                      }
                    }
                  }}
                  className={`aspect-square rounded-xl text-2xl font-black transition ${
                    empty
                      ? "bg-slate-900"
                      : won
                        ? "bg-emerald-600 text-white"
                        : movable
                          ? "bg-sky-400 text-slate-950 hover:bg-sky-300"
                          : "bg-slate-800 text-white"
                  }`}
                >
                  {empty ? "" : tile}
                </button>
              );
            })}
          </div>
        </>
      )}

      {won && (
        <div className="mt-4 rounded-xl bg-emerald-950/70 p-4 text-sm text-emerald-200">
          Puzzle Solved! +5 min reels earned and your 25-min study timer has started.
        </div>
      )}
      {timedOut && (
        <div className="mt-4 rounded-xl bg-red-950/70 p-4 text-sm text-red-200">
          Time&apos;s up (2 minutes elapsed)! Please try again.
        </div>
      )}

      <div className="mt-5 flex gap-3">
        <button
          type="button"
          onClick={onBack}
          className="flex-1 rounded-xl border border-slate-700 py-2 text-sm font-semibold text-slate-200"
        >
          Back
        </button>
        {!won && (
          <button
            type="button"
            onClick={() => resetPuzzle(mode)}
            className="flex-1 rounded-xl bg-slate-800 py-2 text-sm font-semibold text-white"
          >
            New Puzzle
          </button>
        )}
      </div>
    </div>
  );
}

function StudyQuizPanel({
  questions,
  canPlay,
  isLocked,
  onWon,
  onOpenBank,
  onBack,
}: {
  questions: StudyQuestion[];
  canPlay: boolean;
  isLocked: boolean;
  onWon: () => void;
  onOpenBank: () => void;
  onBack: () => void;
}) {
  const quiz = useMemo(() => questions.slice(0, 5), [questions]);
  const [selected, setSelected] = useState<Record<string, number>>({});
  const [result, setResult] = useState<ReturnType<typeof evaluateStudyQuiz> | null>(null);

  if (!canPlay && !result?.passed) {
    return (
      <div className="rounded-2xl border border-slate-800 bg-slate-900 p-6">
        <p className="font-bold text-white">
          {isLocked
            ? "The 25-minute study timer is currently active."
            : "All 6 games for today are completed."}
        </p>
        <button
          type="button"
          onClick={onBack}
          className="mt-4 rounded-xl bg-slate-800 px-4 py-2 text-sm font-semibold text-white"
        >
          Back
        </button>
      </div>
    );
  }

  if (quiz.length === 0) {
    return (
      <div className="rounded-2xl border border-slate-800 bg-slate-900 p-6">
        <p className="font-bold text-white">No MCQs saved yet.</p>
        <button
          type="button"
          onClick={onOpenBank}
          className="mt-4 rounded-xl bg-emerald-600 px-4 py-2 text-sm font-bold text-white"
        >
          Add Your Own Questions
        </button>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-4 rounded-2xl border border-slate-800 bg-slate-900 p-6">
      <div className="flex items-center justify-between">
        <h2 className="text-xl font-bold text-white">
          Study Game ({RULES.studyPassPercent}% Required to Pass)
        </h2>
        <button
          type="button"
          onClick={onBack}
          className="rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-semibold text-slate-300"
        >
          Back
        </button>
      </div>

      {quiz.map((q, idx) => (
        <div key={q.id} className="rounded-xl border border-slate-800 bg-slate-950 p-4">
          <p className="text-xs font-semibold text-emerald-400">
            Q{idx + 1} • {q.subject}
          </p>
          <p className="mt-1 font-semibold text-white">{q.question}</p>
          <div className="mt-3 grid gap-2 sm:grid-cols-2">
            {q.options.map((opt, optIdx) => {
              const active = selected[q.id] === optIdx;
              return (
                <button
                  key={optIdx}
                  type="button"
                  disabled={result !== null}
                  onClick={() => setSelected((prev) => ({ ...prev, [q.id]: optIdx }))}
                  className={`rounded-lg border px-3 py-2 text-left text-sm transition ${
                    active
                      ? "border-indigo-400 bg-indigo-600/30 text-white"
                      : "border-slate-800 bg-slate-900 text-slate-300 hover:border-slate-700"
                  }`}
                >
                  {["A", "B", "C", "D"][optIdx]}. {opt}
                </button>
              );
            })}
          </div>
        </div>
      ))}

      {result && (
        <div
          className={`rounded-xl p-4 text-sm font-semibold ${
            result.passed
              ? "bg-emerald-950/70 text-emerald-200"
              : "bg-red-950/70 text-red-200"
          }`}
        >
          Score: {result.correctCount}/{result.totalCount} ({result.scorePercent}%) —{" "}
          {result.passed
            ? "Passed! +5 min reels earned and 25-min study timer started!"
            : "70% required — review your notes and try again."}
        </div>
      )}

      {!result ? (
        <button
          type="button"
          disabled={Object.keys(selected).length < quiz.length}
          onClick={() => {
            const evaluated = evaluateStudyQuiz(quiz, selected);
            setResult(evaluated);
            if (evaluated.passed) onWon();
          }}
          className="rounded-xl bg-emerald-600 py-3 text-sm font-bold text-white disabled:opacity-40"
        >
          Submit Quiz
        </button>
      ) : (
        !result.passed && (
          <button
            type="button"
            onClick={() => {
              setSelected({});
              setResult(null);
            }}
            className="rounded-xl bg-indigo-600 py-3 text-sm font-bold text-white"
          >
            Retry Quiz
          </button>
        )
      )}
    </div>
  );
}

function QuestionBankPanel({
  questions,
  onAdd,
  onDelete,
  onResetStarters,
}: {
  questions: StudyQuestion[];
  onAdd: (q: StudyQuestion) => void;
  onDelete: (id: string) => void;
  onResetStarters: () => void;
}) {
  const [subject, setSubject] = useState("");
  const [question, setQuestion] = useState("");
  const [optA, setOptA] = useState("");
  const [optB, setOptB] = useState("");
  const [optC, setOptC] = useState("");
  const [optD, setOptD] = useState("");
  const [correctIndex, setCorrectIndex] = useState<0 | 1 | 2 | 3>(0);

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!question.trim() || !optA.trim() || !optB.trim() || !optC.trim() || !optD.trim()) {
      return;
    }
    onAdd({
      id: crypto.randomUUID(),
      subject: subject.trim() || "General",
      question: question.trim(),
      options: [optA.trim(), optB.trim(), optC.trim(), optD.trim()],
      correctIndex,
    });
    setQuestion("");
    setOptA("");
    setOptB("");
    setOptC("");
    setOptD("");
  }

  return (
    <div className="grid gap-6 md:grid-cols-2">
      <form
        onSubmit={handleSubmit}
        className="flex flex-col gap-3 rounded-2xl border border-slate-800 bg-slate-900 p-6"
      >
        <h2 className="text-lg font-bold text-white">Add a New MCQ</h2>
        <input
          value={subject}
          onChange={(e) => setSubject(e.target.value)}
          placeholder="Subject (e.g. Physics, History)"
          className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white"
        />
        <textarea
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="Write your question..."
          rows={3}
          className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white"
        />
        {[
          ["Option A", optA, setOptA],
          ["Option B", optB, setOptB],
          ["Option C", optC, setOptC],
          ["Option D", optD, setOptD],
        ].map(([label, val, setter]) => (
          <input
            key={label as string}
            value={val as string}
            onChange={(e) => (setter as (v: string) => void)(e.target.value)}
            placeholder={label as string}
            className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white"
          />
        ))}
        <div className="flex items-center gap-2 text-sm">
          <span className="text-slate-400">Correct Option:</span>
          {([0, 1, 2, 3] as const).map((idx) => (
            <button
              key={idx}
              type="button"
              onClick={() => setCorrectIndex(idx)}
              className={`rounded-lg px-3 py-1 font-bold ${
                correctIndex === idx ? "bg-emerald-600 text-white" : "bg-slate-800 text-slate-300"
              }`}
            >
              {["A", "B", "C", "D"][idx]}
            </button>
          ))}
        </div>
        <div className="mt-2 flex gap-2">
          <button
            type="submit"
            className="flex-1 rounded-xl bg-indigo-600 py-2.5 text-sm font-bold text-white"
          >
            Save MCQ
          </button>
          <button
            type="button"
            onClick={onResetStarters}
            className="rounded-xl border border-slate-700 px-3 py-2.5 text-xs font-semibold text-slate-300"
          >
            Load Samples
          </button>
        </div>
      </form>

      <div className="flex flex-col gap-3">
        {questions.map((q) => (
          <div
            key={q.id}
            className="flex items-start justify-between gap-3 rounded-xl border border-slate-800 bg-slate-900 p-4"
          >
            <div>
              <p className="text-xs font-semibold text-indigo-400">{q.subject}</p>
              <p className="mt-1 text-sm font-semibold text-white">{q.question}</p>
              <p className="mt-1 text-xs text-emerald-400">
                Ans: {["A", "B", "C", "D"][q.correctIndex]}. {q.options[q.correctIndex]}
              </p>
            </div>
            <button
              type="button"
              onClick={() => onDelete(q.id)}
              className="rounded-lg bg-red-950/60 px-2.5 py-1 text-xs font-semibold text-red-300 hover:bg-red-900"
            >
              Delete
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}
