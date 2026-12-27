import { DateTime } from 'luxon';

/**
 * Fatima's tasbih — the canonical post-prayer dhikr the Prophet ﷺ taught
 * his daughter Fatima (Bukhari 3705, Muslim 2727): 33 SubḥānAllāh,
 * 33 al-Ḥamdu lillāh, 34 Allāhu Akbar = 100. Surfaced as a tap-to-count
 * widget on the next-prayer banner, for the gap between prayers.
 *
 * The daily-resetting localStorage persistence mirrors the Friday Salawat
 * counter (`lib/jumuah.ts`) so the running tally clears at local midnight.
 */

export interface TasbihPhase {
  /** i18n suffix — `tasbih.<key>` is the transliteration + meaning label. */
  key: 'subhanallah' | 'alhamdulillah' | 'allahuakbar';
  /** The phrase itself, in Arabic. */
  arabic: string;
  /** How many of this phrase the round calls for. */
  target: number;
}

export const TASBIH_PHASES: TasbihPhase[] = [
  { key: 'subhanallah', arabic: 'سُبْحَانَ ٱللَّٰه', target: 33 },
  { key: 'alhamdulillah', arabic: 'ٱلْحَمْدُ لِلَّٰه', target: 33 },
  { key: 'allahuakbar', arabic: 'ٱللَّٰهُ أَكْبَر', target: 34 },
];

/** 100 — the full round. */
export const TASBIH_TOTAL = TASBIH_PHASES.reduce((sum, p) => sum + p.target, 0);

export interface TasbihProgress {
  /** Running tally, clamped to 0..TASBIH_TOTAL. */
  count: number;
  /** Active phase index (0..2). Clamps to the last phase once complete. */
  phaseIndex: number;
  /** The active phase. */
  phase: TasbihPhase;
  /** Count accrued within the active phase (0..phase.target). */
  inPhase: number;
  /** True once the whole round of 100 is reached. */
  complete: boolean;
}

/**
 * Pure mapping from a flat 0..100 tally to the current phase + per-phase
 * position. Kept pure so it's trivially testable; the React side wraps it
 * with the 1 Hz tick for the midnight re-read.
 */
export function tasbihProgress(count: number): TasbihProgress {
  const c = Math.max(0, Math.min(TASBIH_TOTAL, count));
  const complete = c >= TASBIH_TOTAL;

  let acc = 0;
  for (let i = 0; i < TASBIH_PHASES.length; i++) {
    const phase = TASBIH_PHASES[i];
    const end = acc + phase.target;
    const isLast = i === TASBIH_PHASES.length - 1;
    if (c < end || isLast) {
      return { count: c, phaseIndex: i, phase, inPhase: c - acc, complete };
    }
    acc = end;
  }

  // Unreachable (the last phase always catches), but keeps TS exhaustive.
  const last = TASBIH_PHASES[TASBIH_PHASES.length - 1];
  return {
    count: c,
    phaseIndex: TASBIH_PHASES.length - 1,
    phase: last,
    inPhase: last.target,
    complete: true,
  };
}

/* -------------------------------------------------------------------------- */
/* Tasbih counter — daily-resetting localStorage key (mirrors salawatKey). */

function tasbihKey(now: Date, tz?: string): string {
  const date = DateTime.fromJSDate(now).setZone(tz ?? 'local').toISODate() ?? '';
  return `miqaat:tasbih:${date}`;
}

export function readTasbih(now: Date, tz?: string): number {
  if (typeof window === 'undefined') return 0;
  const raw = window.localStorage.getItem(tasbihKey(now, tz));
  return raw ? Number(raw) || 0 : 0;
}

export function writeTasbih(now: Date, count: number, tz?: string): void {
  if (typeof window === 'undefined') return;
  window.localStorage.setItem(
    tasbihKey(now, tz),
    String(Math.max(0, Math.min(TASBIH_TOTAL, count))),
  );
}
