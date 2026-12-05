"use client";

import Link from "next/link";
import { useEffect, useState } from "react";

type PhonePreviewTab = "gate" | "study_lock" | "quiz_win";

const PREVIEW_TABS: { id: PhonePreviewTab; label: string }[] = [
  { id: "gate", label: "01. Gate Overlay" },
  { id: "study_lock", label: "02. 25m Lock" },
  { id: "quiz_win", label: "03. 70% MCQ" },
];

const FEATURES = [
  {
    num: "01",
    title: "Automatic App Detection",
    desc: "Polls Android UsageStatsManager every second to detect when Instagram or YouTube enters the foreground.",
  },
  {
    num: "02",
    title: "Full-Screen Gate Overlay",
    desc: "Uses SYSTEM_ALERT_WINDOW to pause autopilot scrolling with a clear choice before the feed loads.",
  },
  {
    num: "03",
    title: "2-Min Zip & Sliding Puzzles",
    desc: "Solve a 4x4 Zip path or 3x3 sliding puzzle within 120 seconds to reset focus and earn 5 minutes.",
  },
  {
    num: "04",
    title: "Custom Study MCQ Bank",
    desc: "Add your own subject questions and answers. Points are only awarded when you score 70% or higher.",
  },
  {
    num: "05",
    title: "Mandatory 25-Min Study Lock",
    desc: "Every completed game triggers a strict 25:00 study countdown before reels or the next game unlocks.",
  },
  {
    num: "06",
    title: "Balanced Daily Limits",
    desc: "Starts at 0 minutes every morning. Capped at 6 games (30 min max) with at least 3 Study games required.",
  },
];

export function LandingPage() {
  const [activeTab, setActiveTab] = useState<PhonePreviewTab>("gate");
  const [demoSeconds, setDemoSeconds] = useState(24 * 60 + 48);

  useEffect(() => {
    const id = setInterval(() => {
      setDemoSeconds((prev) => (prev > 1 ? prev - 1 : 25 * 60));
    }, 1000);
    return () => clearInterval(id);
  }, []);

  const mm = String(Math.floor(demoSeconds / 60)).padStart(2, "0");
  const ss = String(demoSeconds % 60).padStart(2, "0");

  return (
    <div className="min-h-screen bg-[#F6F3EC] text-[#171614]">
      {/* Top Navigation */}
      <header className="border-b border-[#D9D1C2]">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
          <Link href="/" className="flex items-center gap-2.5">
            <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#171614] text-[#F6F3EC]">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <path
                  d="M6 3h12v4l-4 5 4 5v4H6v-4l4-5-4-5V3z"
                  stroke="currentColor"
                  strokeWidth="2"
                  strokeLinejoin="round"
                />
              </svg>
            </span>
            <span className="text-base font-bold tracking-tight">Earn Your Scroll</span>
          </Link>

          <nav className="hidden items-center gap-7 text-sm font-medium text-[#5C5852] md:flex">
            <a href="#about" className="transition hover:text-[#171614]">
              About Us
            </a>
            <a href="#features" className="transition hover:text-[#171614]">
              Features
            </a>
            <a href="#how-it-works" className="transition hover:text-[#171614]">
              How It Works
            </a>
            <a href="#android-setup" className="transition hover:text-[#171614]">
              Permissions
            </a>
          </nav>

          <Link
            href="/app"
            className="rounded-full bg-[#171614] px-4 py-2 text-sm font-semibold text-[#F6F3EC] transition hover:bg-[#D94E28]"
          >
            Open Live App
          </Link>
        </div>
      </header>

      {/* Hero Section */}
      <section className="border-b border-[#D9D1C2]">
        <div className="mx-auto grid max-w-6xl gap-12 px-6 py-14 lg:grid-cols-12 lg:items-center lg:py-20">
          {/* Left Copy */}
          <div className="lg:col-span-7">
            <p className="font-mono-timer text-xs font-bold uppercase tracking-[0.16em] text-[#D94E28]">
              Kotlin + Jetpack Compose • Study-First Scroll Blocker
            </p>

            <h1 className="font-serif-display mt-4 text-5xl leading-[1.02] tracking-tight text-[#171614] sm:text-6xl lg:text-[68px]">
              Don&apos;t just scroll.{" "}
              <span className="italic text-[#D94E28]">Earn every minute.</span>
            </h1>

            <p className="mt-5 max-w-xl text-base leading-relaxed text-[#5C5852] sm:text-lg">
              When boredom or stress pulls you into Instagram or YouTube Shorts,{" "}
              <strong className="font-semibold text-[#171614]">Earn Your Scroll</strong> pauses the
              feed. Beat a 2-minute puzzle or pass your own MCQ quiz to earn{" "}
              <strong className="font-semibold text-[#171614]">5 minutes of reels</strong> —
              followed by a mandatory{" "}
              <strong className="font-semibold text-[#171614]">25-minute study timer</strong>.
            </p>

            <div className="mt-8 flex flex-wrap items-center gap-3.5">
              <Link
                href="/app"
                className="inline-flex items-center gap-2 rounded-full bg-[#D94E28] px-6 py-3.5 text-sm font-bold text-white transition hover:bg-[#b83f1e]"
              >
                Try Interactive Simulator
                <span aria-hidden="true">-&gt;</span>
              </Link>
              <a
                href="#about"
                className="inline-flex items-center rounded-full border border-[#171614]/25 px-5 py-3.5 text-sm font-semibold text-[#171614] transition hover:border-[#171614] hover:bg-[#EDE8DC]"
              >
                About Our Mission
              </a>
            </div>

            {/* Hard Rules Ledger */}
            <div className="mt-12 grid grid-cols-2 gap-6 border-t border-[#D9D1C2] pt-7 sm:grid-cols-4">
              <div>
                <p className="font-mono-timer text-2xl font-bold text-[#171614]">00:00</p>
                <p className="mt-1 text-xs font-medium text-[#5C5852]">
                  Resets to zero every morning
                </p>
              </div>
              <div>
                <p className="font-mono-timer text-2xl font-bold text-[#1F6E4A]">+05:00</p>
                <p className="mt-1 text-xs font-medium text-[#5C5852]">
                  Reels time earned per game
                </p>
              </div>
              <div>
                <p className="font-mono-timer text-2xl font-bold text-[#D94E28]">25:00</p>
                <p className="mt-1 text-xs font-medium text-[#5C5852]">
                  Mandatory study lock after games
                </p>
              </div>
              <div>
                <p className="font-mono-timer text-2xl font-bold text-[#171614]">3 / 6</p>
                <p className="mt-1 text-xs font-medium text-[#5C5852]">
                  Max 6 games (30m), min 3 study
                </p>
              </div>
            </div>
          </div>

          {/* Right Handset Mockup */}
          <div className="lg:col-span-5">
            <div className="mx-auto max-w-[350px]">
              <div className="mb-3 flex justify-between gap-1.5 rounded-xl border border-[#D9D1C2] bg-[#EDE8DC] p-1">
                {PREVIEW_TABS.map((tab) => (
                  <button
                    key={tab.id}
                    type="button"
                    onClick={() => setActiveTab(tab.id)}
                    className={`flex-1 rounded-lg px-2.5 py-1.5 text-xs font-semibold transition ${
                      activeTab === tab.id
                        ? "bg-[#171614] text-[#F6F3EC]"
                        : "text-[#5C5852] hover:text-[#171614]"
                    }`}
                  >
                    {tab.label}
                  </button>
                ))}
              </div>

              <div className="rounded-[38px] border-[7px] border-[#1F1E1C] bg-[#141413] p-3.5 text-[#F6F3EC] shadow-[0_24px_60px_-20px_rgba(23,22,20,0.38)]">
                <div className="mx-auto mb-3 h-1.5 w-16 rounded-full bg-[#2E2D2A]" />

                <div className="flex min-h-[430px] flex-col justify-between rounded-[26px] border border-white/10 bg-[#1B1A18] p-5">
                  {activeTab === "gate" && (
                    <>
                      <div>
                        <div className="flex items-center justify-between text-[11px] text-[#A8A298]">
                          <span className="font-mono-timer uppercase">Instagram Paused</span>
                          <span className="font-mono-timer text-[#D94E28]">00:00 LEFT</span>
                        </div>

                        <h2 className="font-serif-display mt-5 text-3xl leading-tight text-white">
                          Play a game first.
                        </h2>
                        <p className="mt-2 text-xs leading-relaxed text-[#B6B0A6]">
                          Complete 1 of your 6 daily games to unlock 5 minutes of scroll time.
                        </p>

                        <div className="mt-5 space-y-2.5">
                          <div className="rounded-xl border border-white/12 bg-[#252421] p-3.5">
                            <div className="flex items-center justify-between">
                              <span className="text-sm font-bold text-white">Normal Game</span>
                              <span className="font-mono-timer text-[11px] text-[#9CC5F8]">
                                2 MIN PUZZLE
                              </span>
                            </div>
                            <p className="mt-1 text-[11px] text-[#A8A298]">
                              4x4 Zip or 3x3 sliding puzzle • Max 3/day
                            </p>
                          </div>

                          <div className="rounded-xl border border-[#2C8B5E]/50 bg-[#1B2A23] p-3.5">
                            <div className="flex items-center justify-between">
                              <span className="text-sm font-bold text-white">Study Game</span>
                              <span className="font-mono-timer text-[11px] text-[#6EE7B7]">
                                &gt;= 70% PASS
                              </span>
                            </div>
                            <p className="mt-1 text-[11px] text-[#B7D4C5]">
                              Your own custom MCQs • Min 3/day required
                            </p>
                          </div>
                        </div>
                      </div>

                      <div className="mt-6 rounded-xl border border-white/15 py-2.5 text-center text-xs font-semibold text-[#D6D1C7]">
                        Return Home
                      </div>
                    </>
                  )}

                  {activeTab === "study_lock" && (
                    <>
                      <div className="flex items-center justify-between text-[11px] text-[#A8A298]">
                        <span className="font-mono-timer uppercase">Study Cooldown</span>
                        <span className="font-mono-timer text-[#6EE7B7]">+05:00 EARNED</span>
                      </div>

                      <div className="my-auto py-8 text-center">
                        <p className="text-xs font-semibold uppercase tracking-widest text-[#FBBF24]">
                          Focus Lock Active
                        </p>
                        <h2 className="font-serif-display mt-2 text-3xl text-white">
                          Study for 25 minutes
                        </h2>
                        <p className="font-mono-timer mt-5 text-5xl font-bold tracking-tight text-[#FDE68A]">
                          {mm}:{ss}
                        </p>
                        <p className="mt-4 text-xs leading-relaxed text-[#B6B0A6]">
                          Your 5 minutes of reels and next game unlock automatically once this
                          timer reaches zero.
                        </p>
                      </div>

                      <div className="rounded-xl border border-white/15 py-2.5 text-center text-xs font-semibold text-[#D6D1C7]">
                        Return Home
                      </div>
                    </>
                  )}

                  {activeTab === "quiz_win" && (
                    <>
                      <div>
                        <div className="flex items-center justify-between text-[11px] text-[#A8A298]">
                          <span className="font-mono-timer uppercase">Study MCQ Result</span>
                          <span className="font-mono-timer text-[#6EE7B7]">4 / 5 • 80%</span>
                        </div>
                        <h2 className="font-serif-display mt-4 text-3xl text-white">
                          Passed! 5 min reels earned.
                        </h2>
                        <div className="mt-4 rounded-xl border border-[#2C8B5E]/40 bg-[#182620] p-3.5 text-xs text-[#CBE6D8]">
                          &ldquo;Which keyword declares a read-only variable in Kotlin?&rdquo;
                          <p className="mt-2 font-bold text-[#6EE7B7]">Selected: C. val ✓</p>
                        </div>
                        <div className="mt-3 rounded-xl border border-white/10 bg-[#252421] p-3 text-xs text-[#C7C2B8]">
                          Next step: 25:00 study cooldown timer has started.
                        </div>
                      </div>

                      <Link
                        href="/app"
                        className="mt-6 block rounded-xl bg-[#D94E28] py-2.5 text-center text-xs font-bold text-white transition hover:bg-[#b83f1e]"
                      >
                        Try It Yourself -&gt;
                      </Link>
                    </>
                  )}
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* About Us Section */}
      <section id="about" className="border-b border-[#D9D1C2] bg-[#EDE8DC]/60">
        <div className="mx-auto grid max-w-6xl gap-10 px-6 py-16 lg:grid-cols-12 lg:items-start">
          <div className="lg:col-span-5">
            <p className="font-mono-timer text-xs font-bold uppercase tracking-widest text-[#D94E28]">
              About Us
            </p>
            <h2 className="font-serif-display mt-2 text-4xl leading-tight text-[#171614]">
              Built for the moment stress sends you straight to Reels.
            </h2>
          </div>

          <div className="space-y-5 lg:col-span-7">
            <p className="text-base leading-relaxed text-[#3F3C37]">
              Most app blockers treat students like robots: they lock everything permanently, feel
              punishing, and end up uninstalled during exam week.{" "}
              <strong className="font-semibold text-[#171614]">Earn Your Scroll</strong> was
              created around a simpler, kinder truth — taking a short break is fine, as long as it
              is intentional.
            </p>
            <p className="text-base leading-relaxed text-[#5C5852]">
              Instead of mindless infinite feeds, every 5-minute scroll break is earned through a
              quick mental reset or your own study flashcards, followed by a calm 25-minute focus
              block. No dark patterns, no external tracking, and clear daily boundaries capped at 30
              minutes total.
            </p>

            <div className="grid gap-4 pt-2 sm:grid-cols-3">
              {[
                {
                  label: "Intentional Friction",
                  text: "Pauses autopilot habits right when Instagram or YouTube opens.",
                },
                {
                  label: "Your Own Notes",
                  text: "You author the MCQ bank from your actual classes and exams.",
                },
                {
                  label: "On-Device First",
                  text: "Runs locally on Android with zero accounts or cloud lock-in required.",
                },
              ].map((pillar) => (
                <div
                  key={pillar.label}
                  className="rounded-xl border border-[#D9D1C2] bg-[#F6F3EC] p-4"
                >
                  <p className="text-sm font-bold text-[#171614]">{pillar.label}</p>
                  <p className="mt-1 text-xs leading-relaxed text-[#5C5852]">{pillar.text}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Features Section */}
      <section id="features" className="border-b border-[#D9D1C2]">
        <div className="mx-auto max-w-6xl px-6 py-16">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <p className="font-mono-timer text-xs font-bold uppercase tracking-widest text-[#5C5852]">
                Features
              </p>
              <h2 className="font-serif-display mt-2 text-4xl text-[#171614]">
                Everything needed to turn scrolling into study momentum
              </h2>
            </div>
            <Link
              href="/app"
              className="text-sm font-bold text-[#D94E28] hover:underline"
            >
              Launch Web Simulator -&gt;
            </Link>
          </div>

          <div className="mt-10 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {FEATURES.map((feat) => (
              <div
                key={feat.num}
                className="flex flex-col justify-between rounded-2xl border border-[#D9D1C2] bg-[#FAF8F3] p-6"
              >
                <div>
                  <span className="font-mono-timer text-xs font-bold text-[#D94E28]">
                    {feat.num}
                  </span>
                  <h3 className="mt-3 text-lg font-bold text-[#171614]">{feat.title}</h3>
                  <p className="mt-2 text-sm leading-relaxed text-[#5C5852]">{feat.desc}</p>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* How It Works */}
      <section id="how-it-works" className="border-b border-[#D9D1C2]">
        <div className="mx-auto max-w-6xl px-6 py-16">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <p className="font-mono-timer text-xs font-bold uppercase tracking-widest text-[#5C5852]">
                The Daily Loop
              </p>
              <h2 className="font-serif-display mt-2 text-4xl text-[#171614]">
                Breaks autopilot scrolling in 4 strict steps
              </h2>
            </div>
            <p className="max-w-md text-sm text-[#5C5852]">
              No fluffy streak gimmicks — just four clear rules that reset to 0 minutes every
              single day.
            </p>
          </div>

          <div className="mt-10 grid gap-px overflow-hidden rounded-2xl border border-[#D9D1C2] bg-[#D9D1C2] md:grid-cols-4">
            {[
              {
                step: "01",
                title: "Detect",
                body: "A foreground service polls UsageStatsManager every second and detects when Instagram or YouTube opens.",
              },
              {
                step: "02",
                title: "Block Overlay",
                body: "SYSTEM_ALERT_WINDOW presents a full-screen gate: \"Play a game first.\" No balance means no scrolling.",
              },
              {
                step: "03",
                title: "Earn 5 Min",
                body: "Solve a 2-minute puzzle or score at least 70% on your own MCQs to earn +5 minutes of scroll time.",
              },
              {
                step: "04",
                title: "25-Min Study",
                body: "Every completed game triggers a 25-minute \"Study for 25 minutes\" lock before reels or the next game unlocks.",
              },
            ].map((item) => (
              <div key={item.step} className="bg-[#F6F3EC] p-6">
                <span className="font-mono-timer text-xs font-bold text-[#D94E28]">
                  {item.step}
                </span>
                <h3 className="mt-3 text-lg font-bold text-[#171614]">{item.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-[#5C5852]">{item.body}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Two Games Comparison */}
      <section id="two-games" className="border-b border-[#D9D1C2]">
        <div className="mx-auto max-w-6xl px-6 py-16">
          <p className="font-mono-timer text-xs font-bold uppercase tracking-widest text-[#5C5852]">
            Earned Scroll Mechanics
          </p>
          <h2 className="font-serif-display mt-2 text-4xl text-[#171614]">
            6 games a day max — at least 3 must be Study games
          </h2>

          <div className="mt-10 grid gap-6 md:grid-cols-2">
            {/* Normal Game Card */}
            <div className="flex flex-col justify-between rounded-2xl border border-[#D9D1C2] bg-[#EDE8DC] p-7">
              <div>
                <div className="flex items-center justify-between">
                  <span className="rounded-full border border-[#171614]/20 px-3 py-1 text-xs font-bold uppercase tracking-wide text-[#171614]">
                    Option 01 • Normal Game
                  </span>
                  <span className="font-mono-timer text-xs font-bold text-[#5C5852]">
                    MAX 3 / DAY
                  </span>
                </div>

                <h3 className="font-serif-display mt-5 text-3xl text-[#171614]">
                  2-Min Zip Solve &amp; Sliding Puzzle
                </h3>
                <p className="mt-3 text-sm leading-relaxed text-[#5C5852]">
                  Shifts your brain from passive doomscrolling to active problem solving. Connect{" "}
                  <strong className="text-[#171614]">1 to 5 across all 16 Zip cells</strong> or order
                  the <strong className="text-[#171614]">3x3 sliding puzzle</strong> within 120
                  seconds.
                </p>

                <div className="mt-6 grid max-w-[180px] grid-cols-3 gap-1.5 rounded-xl border border-[#D9D1C2] bg-[#F6F3EC] p-2.5">
                  {[1, 2, 3, 4, 5, 6, 7, 0, 8].map((n, i) => (
                    <div
                      key={i}
                      className={`flex aspect-square items-center justify-center rounded-md font-mono-timer text-sm font-bold ${
                        n === 0
                          ? "bg-[#E2DCCE]"
                          : n === 8
                            ? "bg-[#D94E28] text-white"
                            : "bg-[#171614] text-[#F6F3EC]"
                      }`}
                    >
                      {n === 0 ? "" : n}
                    </div>
                  ))}
                </div>
              </div>

              <p className="mt-6 border-t border-[#D9D1C2] pt-4 text-xs text-[#5C5852]">
                Once 3 Normal games are completed, the Normal option locks automatically so at least
                3 Study games are guaranteed.
              </p>
            </div>

            {/* Study Game Card */}
            <div className="flex flex-col justify-between rounded-2xl bg-[#171614] p-7 text-[#F6F3EC]">
              <div>
                <div className="flex items-center justify-between">
                  <span className="rounded-full border border-white/20 px-3 py-1 text-xs font-bold uppercase tracking-wide text-[#6EE7B7]">
                    Option 02 • Study Game
                  </span>
                  <span className="font-mono-timer text-xs font-bold text-[#6EE7B7]">
                    MIN 3 / DAY
                  </span>
                </div>

                <h3 className="font-serif-display mt-5 text-3xl text-white">
                  Your Own MCQ Quiz (70% Pass Rule)
                </h3>
                <p className="mt-3 text-sm leading-relaxed text-[#B8B2A6]">
                  Students author their own subject questions inside the app. Scroll points are only
                  awarded when at least <strong className="text-white">70% of answers</strong> are
                  correct.
                </p>

                <div className="mt-6 rounded-xl border border-white/12 bg-[#22211E] p-4 text-xs">
                  <p className="font-mono-timer text-[11px] uppercase text-[#6EE7B7]">
                    Custom Question Bank
                  </p>
                  <p className="mt-1.5 font-semibold text-white">
                    &ldquo;Article 21 of the Indian Constitution protects?&rdquo;
                  </p>
                  <div className="mt-2.5 grid grid-cols-2 gap-1.5 text-[11px] text-[#C8C2B8]">
                    <span className="rounded bg-white/5 px-2 py-1">A. Equality</span>
                    <span className="rounded border border-[#6EE7B7]/40 bg-[#1F6E4A]/30 px-2 py-1 text-white">
                      B. Life &amp; Liberty ✓
                    </span>
                  </div>
                </div>
              </div>

              <div className="mt-6 flex items-center justify-between border-t border-white/15 pt-4 text-xs">
                <span className="text-[#B8B2A6]">Scoring below 70% requires a retry</span>
                <Link href="/app" className="font-bold text-[#6EE7B7] hover:underline">
                  Test MCQs Live -&gt;
                </Link>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Android Technical & Permissions */}
      <section id="android-setup" className="border-b border-[#D9D1C2]">
        <div className="mx-auto max-w-6xl px-6 py-16">
          <div className="grid gap-10 lg:grid-cols-12">
            <div className="lg:col-span-5">
              <p className="font-mono-timer text-xs font-bold uppercase tracking-widest text-[#D94E28]">
                On-Device Android Architecture
              </p>
              <h2 className="font-serif-display mt-2 text-4xl text-[#171614]">
                Permissions required on a real Android phone
              </h2>
              <p className="mt-3 text-sm leading-relaxed text-[#5C5852]">
                Detecting other apps and drawing a system lock screen requires native Kotlin (
                <code className="font-mono-timer text-xs">android/</code>). Note:{" "}
                <code className="font-mono-timer text-xs">UsageStatsManager</code> detects the full
                Instagram and YouTube app packages.
              </p>
            </div>

            <div className="grid gap-4 sm:grid-cols-2 lg:col-span-7">
              {[
                {
                  perm: "PACKAGE_USAGE_STATS",
                  title: "Usage Access",
                  desc: "Enabled in Settings -> Usage Access so the service knows when Instagram or YouTube enters the foreground.",
                },
                {
                  perm: "SYSTEM_ALERT_WINDOW",
                  title: "Display Over Other Apps",
                  desc: "Draws the full-screen \"Play a game first\" and 25-min study lock overlay above target apps.",
                },
                {
                  perm: "POST_NOTIFICATIONS",
                  title: "Foreground Guard (Android 13+)",
                  desc: "Keeps the guard notification alive with live remaining reels time and study cooldown.",
                },
                {
                  perm: "BATTERY_UNRESTRICTED",
                  title: "Battery Optimization Off",
                  desc: "Prevents Xiaomi, Realme, Vivo, and Samsung OS battery killers from stopping the background service.",
                },
              ].map((p) => (
                <div
                  key={p.perm}
                  className="rounded-xl border border-[#D9D1C2] bg-[#FAF8F3] p-5"
                >
                  <p className="font-mono-timer text-[11px] font-bold text-[#D94E28]">{p.perm}</p>
                  <h3 className="mt-1.5 text-base font-bold text-[#171614]">{p.title}</h3>
                  <p className="mt-1.5 text-xs leading-relaxed text-[#5C5852]">{p.desc}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Bottom CTA Banner */}
      <section className="border-b border-[#D9D1C2] bg-[#171614] text-[#F6F3EC]">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-6 px-6 py-12">
          <div>
            <h2 className="font-serif-display text-3xl text-white sm:text-4xl">
              Ready to test the 25-minute focus loop?
            </h2>
            <p className="mt-2 text-sm text-[#B8B2A6]">
              Try the interactive Zip Solve, 3x3 Sliding Puzzle, and Custom MCQ Quiz directly in
              your browser.
            </p>
          </div>
          <Link
            href="/app"
            className="rounded-full bg-[#D94E28] px-6 py-3.5 text-sm font-bold text-white transition hover:bg-[#b83f1e]"
          >
            Open Live Simulator -&gt;
          </Link>
        </div>
      </section>

      {/* Footer */}
      <footer className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-6 py-8 text-xs text-[#5C5852]">
        <div>
          <strong className="text-[#171614]">Earn Your Scroll</strong> — Kotlin + Jetpack Compose (
          <code className="font-mono-timer">android/</code>) &amp; vinext on Cloudflare Workers (
          <code className="font-mono-timer">web/</code>)
        </div>
        <div className="flex flex-wrap gap-5 font-medium">
          <a href="#about" className="hover:text-[#171614]">
            About Us
          </a>
          <a href="#features" className="hover:text-[#171614]">
            Features
          </a>
          <Link href="/app" className="hover:text-[#171614]">
            Interactive App
          </Link>
          <a href="/api/rules" target="_blank" rel="noreferrer" className="hover:text-[#171614]">
            /api/rules
          </a>
          <a href="/api/health" target="_blank" rel="noreferrer" className="hover:text-[#171614]">
            /api/health
          </a>
        </div>
      </footer>
    </div>
  );
}
