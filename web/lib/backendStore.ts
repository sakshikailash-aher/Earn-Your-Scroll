import { mkdir, readFile, writeFile } from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import {
  createInitialSnapshot,
  type DailyQuotaSnapshot,
  type GameChoice,
  normalizeForDate,
  recordGameCompleted,
  RULES,
  STARTER_QUESTIONS,
  type StudyQuestion,
  todayDateKey,
} from "./earnYourScroll.ts";

export interface BlockedAppRecord {
  id: string;
  userId: string;
  packageName: string;
  appName: string;
  isBlocked: boolean;
  updatedAt: string;
}

export interface StoredStudyQuestion extends StudyQuestion {
  userId: string;
  rewardMinutes: number;
  createdAt: string;
}

interface PersistedDatabase {
  states: Record<string, DailyQuotaSnapshot>;
  questions: Record<string, StoredStudyQuestion[]>;
  seededQuestionsForUser: Record<string, boolean>;
  apps: Record<string, BlockedAppRecord[]>;
}

const DEFAULT_USER_ID = "default-student";

function createDefaultApps(userId: string): BlockedAppRecord[] {
  const now = new Date().toISOString();
  return [
    {
      id: "app-instagram",
      userId,
      packageName: "com.instagram.android",
      appName: "Instagram",
      isBlocked: true,
      updatedAt: now,
    },
    {
      id: "app-youtube",
      userId,
      packageName: "com.google.android.youtube",
      appName: "YouTube",
      isBlocked: true,
      updatedAt: now,
    },
  ];
}

function createStarterQuestionsForUser(userId: string): StoredStudyQuestion[] {
  const now = new Date().toISOString();
  return STARTER_QUESTIONS.map((q) => ({
    ...q,
    userId,
    rewardMinutes: RULES.earnedReelsMinutesPerGame,
    createdAt: now,
  }));
}

function emptyDb(): PersistedDatabase {
  return {
    states: {},
    questions: {},
    seededQuestionsForUser: {},
    apps: {},
  };
}

export class BackendStore {
  private dbCache: PersistedDatabase | null = null;
  private writeQueue: Promise<void> = Promise.resolve();
  private storagePath: string | null;

  constructor(customPath?: string) {
    this.storagePath = customPath ?? path.join(os.tmpdir(), "earn-your-scroll-db.json");
  }

  private async loadDb(): Promise<PersistedDatabase> {
    if (this.dbCache) return this.dbCache;

    if (this.storagePath) {
      try {
        const raw = await readFile(this.storagePath, "utf8");
        const parsed = JSON.parse(raw) as Partial<PersistedDatabase>;
        this.dbCache = {
          states: parsed.states ?? {},
          questions: parsed.questions ?? {},
          seededQuestionsForUser: parsed.seededQuestionsForUser ?? {},
          apps: parsed.apps ?? {},
        };
        return this.dbCache;
      } catch {
        // First run or unreadable disk: initialize fresh in memory and persist below.
      }
    }

    this.dbCache = emptyDb();
    return this.dbCache;
  }

  private async persistDb(db: PersistedDatabase): Promise<void> {
    this.dbCache = db;
    const targetPath = this.storagePath;
    if (!targetPath) return;

    this.writeQueue = this.writeQueue.then(async () => {
      try {
        await mkdir(path.dirname(targetPath), { recursive: true });
        await writeFile(targetPath, JSON.stringify(db, null, 2), "utf8");
      } catch {
        // Keep in-memory cache working even on read-only serverless filesystems.
      }
    });
    await this.writeQueue;
  }

  private normalizeUserId(userId?: string | null): string {
    const trimmed = userId?.trim();
    return trimmed && trimmed.length > 0 ? trimmed : DEFAULT_USER_ID;
  }

  async getState(userId?: string | null, nowMs = Date.now()): Promise<DailyQuotaSnapshot & { userId: string }> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    const today = todayDateKey(new Date(nowMs));
    const existing = db.states[uid];
    const normalized = existing ? normalizeForDate(existing, today) : createInitialSnapshot(today);

    if (!existing || normalized.dateKey !== existing.dateKey) {
      db.states[uid] = normalized;
      await this.persistDb(db);
    }

    return { userId: uid, ...normalized };
  }

  async completeGame(
    userId: string | null | undefined,
    choice: GameChoice,
    nowMs = Date.now()
  ): Promise<DailyQuotaSnapshot & { userId: string }> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    const today = todayDateKey(new Date(nowMs));
    const current = db.states[uid]
      ? normalizeForDate(db.states[uid], today)
      : createInitialSnapshot(today);
    const updated = recordGameCompleted(current, choice, nowMs, today);
    db.states[uid] = updated;
    await this.persistDb(db);
    return { userId: uid, ...updated };
  }

  async adjustStateDeltas(
    userId: string | null | undefined,
    earnedMinsDelta = 0,
    usedMinsDelta = 0,
    nowMs = Date.now()
  ): Promise<DailyQuotaSnapshot & { userId: string }> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    const today = todayDateKey(new Date(nowMs));
    const current = db.states[uid]
      ? normalizeForDate(db.states[uid], today)
      : createInitialSnapshot(today);
    const deltaSecs = Math.round((earnedMinsDelta - usedMinsDelta) * 60);
    const nextReels = Math.max(
      0,
      Math.min(RULES.maxGamesPerDay * RULES.earnedReelsSecondsPerGame, current.reelsSecondsRemaining + deltaSecs)
    );
    const updated: DailyQuotaSnapshot = {
      ...current,
      reelsSecondsRemaining: nextReels,
    };
    db.states[uid] = updated;
    await this.persistDb(db);
    return { userId: uid, ...updated };
  }

  async resetState(userId?: string | null, nowMs = Date.now()): Promise<DailyQuotaSnapshot & { userId: string }> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    const fresh = createInitialSnapshot(todayDateKey(new Date(nowMs)));
    db.states[uid] = fresh;
    await this.persistDb(db);
    return { userId: uid, ...fresh };
  }

  async listQuestions(userId?: string | null): Promise<StoredStudyQuestion[]> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    if (!db.seededQuestionsForUser[uid]) {
      db.questions[uid] = createStarterQuestionsForUser(uid);
      db.seededQuestionsForUser[uid] = true;
      await this.persistDb(db);
    }
    return db.questions[uid] ?? [];
  }

  async createQuestion(input: {
    userId?: string | null;
    subject?: string;
    question: string;
    options: [string, string, string, string];
    correctIndex: 0 | 1 | 2 | 3;
    rewardMinutes?: number;
  }): Promise<StoredStudyQuestion> {
    const uid = this.normalizeUserId(input.userId);
    const db = await this.loadDb();
    const current = await this.listQuestions(uid);

    const created: StoredStudyQuestion = {
      id: crypto.randomUUID(),
      userId: uid,
      subject: input.subject?.trim() || "General",
      question: input.question.trim(),
      options: [
        input.options[0].trim(),
        input.options[1].trim(),
        input.options[2].trim(),
        input.options[3].trim(),
      ],
      correctIndex: input.correctIndex,
      rewardMinutes: input.rewardMinutes ?? RULES.earnedReelsMinutesPerGame,
      createdAt: new Date().toISOString(),
    };

    db.questions[uid] = [created, ...current];
    db.seededQuestionsForUser[uid] = true;
    await this.persistDb(db);
    return created;
  }

  async deleteQuestion(id: string, userId?: string | null): Promise<boolean> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    const current = await this.listQuestions(uid);
    const filtered = current.filter((q) => q.id !== id);
    if (filtered.length === current.length) return false;
    db.questions[uid] = filtered;
    await this.persistDb(db);
    return true;
  }

  async restoreStarterQuestions(userId?: string | null): Promise<StoredStudyQuestion[]> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    const current = await this.listQuestions(uid);
    const existingIds = new Set(current.map((q) => q.id));
    const missing = createStarterQuestionsForUser(uid).filter((q) => !existingIds.has(q.id));
    const merged = [...current, ...missing];
    db.questions[uid] = merged;
    db.seededQuestionsForUser[uid] = true;
    await this.persistDb(db);
    return merged;
  }

  async listApps(userId?: string | null): Promise<BlockedAppRecord[]> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    if (!db.apps[uid]) {
      db.apps[uid] = createDefaultApps(uid);
      await this.persistDb(db);
    }
    return db.apps[uid];
  }

  async upsertApp(input: {
    userId?: string | null;
    packageName: string;
    appName: string;
    isBlocked?: boolean;
  }): Promise<BlockedAppRecord> {
    const uid = this.normalizeUserId(input.userId);
    const db = await this.loadDb();
    const current = await this.listApps(uid);
    const pkg = input.packageName.trim();
    const name = input.appName.trim();
    const now = new Date().toISOString();

    const existingIdx = current.findIndex((a) => a.packageName === pkg);
    if (existingIdx !== -1) {
      const updated: BlockedAppRecord = {
        ...current[existingIdx],
        appName: name || current[existingIdx].appName,
        isBlocked: input.isBlocked ?? current[existingIdx].isBlocked,
        updatedAt: now,
      };
      const next = [...current];
      next[existingIdx] = updated;
      db.apps[uid] = next;
      await this.persistDb(db);
      return updated;
    }

    const created: BlockedAppRecord = {
      id: crypto.randomUUID(),
      userId: uid,
      packageName: pkg,
      appName: name,
      isBlocked: input.isBlocked ?? true,
      updatedAt: now,
    };
    db.apps[uid] = [...current, created];
    await this.persistDb(db);
    return created;
  }

  async toggleApp(id: string, isBlocked: boolean, userId?: string | null): Promise<BlockedAppRecord | null> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    const current = await this.listApps(uid);
    const idx = current.findIndex((a) => a.id === id || a.packageName === id);
    if (idx === -1) return null;
    const updated: BlockedAppRecord = {
      ...current[idx],
      isBlocked,
      updatedAt: new Date().toISOString(),
    };
    const next = [...current];
    next[idx] = updated;
    db.apps[uid] = next;
    await this.persistDb(db);
    return updated;
  }

  async deleteApp(id: string, userId?: string | null): Promise<boolean> {
    const uid = this.normalizeUserId(userId);
    const db = await this.loadDb();
    const current = await this.listApps(uid);
    const filtered = current.filter((a) => a.id !== id && a.packageName !== id);
    if (filtered.length === current.length) return false;
    db.apps[uid] = filtered;
    await this.persistDb(db);
    return true;
  }
}

const globalForStore = globalThis as typeof globalThis & { __eysBackendStore?: BackendStore };

export function getBackendStore(): BackendStore {
  if (!globalForStore.__eysBackendStore) {
    const configuredPath =
      process.env.EYS_DB_PATH || path.join(os.tmpdir(), "earn-your-scroll-db.json");
    globalForStore.__eysBackendStore = new BackendStore(configuredPath);
  }
  return globalForStore.__eysBackendStore;
}
