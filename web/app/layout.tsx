import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Earn Your Scroll — Study-First Scroll Blocker for Students",
  description:
    "Instagram aur YouTube Shorts kholne par 2-minute puzzle ya apne custom MCQ quiz se 5-minute reels time earn karein, har game ke baad 25-minute padhai timer ke saath.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="anonymous" />
        <link
          href="https://fonts.googleapis.com/css2?family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@500;700&family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap"
          rel="stylesheet"
        />
      </head>
      <body className="antialiased selection:bg-[#D94E28]/20 selection:text-[#171614]">
        {children}
      </body>
    </html>
  );
}
