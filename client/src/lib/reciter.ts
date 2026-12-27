import type { AppSettings, CustomReciter, PrayerName } from '@/types';

const PER_PRAYER_RECITER_KEY: Partial<Record<PrayerName, keyof AppSettings>> = {
  fajr: 'reciter_fajr',
  dhuhr: 'reciter_dhuhr',
  asr: 'reciter_asr',
  maghrib: 'reciter_maghrib',
  isha: 'reciter_isha',
};

/**
 * Custom-reciter id encoding. Stored in settings as `custom:<numericId>`
 * so it sits in the same single string field as built-in reciter ids
 * (`makkah`, `madina`, ...) without needing a parallel column.
 */
/**
 * Per-prayer pre-alert sound override keys. Empty value → fall back to the
 * default OS notification chime. No sunrise entry (never plays an athan),
 * matching PER_PRAYER_RECITER_KEY above.
 */
const PRE_SOUND_KEY: Partial<Record<PrayerName, keyof AppSettings>> = {
  fajr: 'pre_sound_fajr',
  dhuhr: 'pre_sound_dhuhr',
  asr: 'pre_sound_asr',
  maghrib: 'pre_sound_maghrib',
  isha: 'pre_sound_isha',
};

/** Prayers that can have a pre-alert sound picker, in display order. */
export const PRE_SOUND_PRAYERS: PrayerName[] = [
  'fajr', 'dhuhr', 'asr', 'maghrib', 'isha',
];

/** The settings key holding a prayer's pre-alert sound override, if any. */
export function preSoundKey(prayer: PrayerName): keyof AppSettings | undefined {
  return PRE_SOUND_KEY[prayer];
}

/**
 * Resolve the pre-alert reminder sound for a prayer. Returns a built-in
 * reciter id to play as the reminder, or null to fall back to the default
 * OS notification chime (the behaviour for every prayer before v1.1.x).
 */
export function resolvePreAlertSound(prayer: PrayerName, settings: AppSettings): string | null {
  const key = PRE_SOUND_KEY[prayer];
  if (!key) return null;
  const value = (settings[key] as string | undefined)?.trim();
  return value && value.length > 0 ? value : null;
}

const CUSTOM_PREFIX = 'custom:';

export function isCustomReciterId(id: string): boolean {
  return id.startsWith(CUSTOM_PREFIX);
}

export function buildCustomReciterId(rowId: number): string {
  return `${CUSTOM_PREFIX}${rowId}`;
}

export function parseCustomReciterId(id: string): number | null {
  if (!id.startsWith(CUSTOM_PREFIX)) return null;
  const n = Number(id.slice(CUSTOM_PREFIX.length));
  return Number.isInteger(n) && n > 0 ? n : null;
}

/**
 * Returns the reciter id to use for a given prayer:
 * the per-prayer override if set, otherwise the global default.
 * Sunrise has no override key — returns the global setting unchanged.
 */
export function resolveReciter(prayer: PrayerName, settings: AppSettings): string {
  const key = PER_PRAYER_RECITER_KEY[prayer];
  if (!key) return settings.reciter;
  const override = (settings[key] as string | undefined)?.trim();
  return override && override.length > 0 ? override : settings.reciter;
}

export interface AthanSource {
  /** Audio URL the global <audio> element should load. */
  url: string;
  /** Reciter id (built-in like `makkah` or custom like `custom:42`). */
  reciterId: string;
  /** Display label (built-in name or custom row's `name`). */
  displayName: string;
}

/**
 * Translate a reciter id into a playable audio URL + display name.
 *
 * - `none` → returns null (caller should skip Athan playback)
 * - `custom:<n>` → looks up the row in `customReciters` and points at the
 *   server's streaming endpoint. Returns null if the row no longer exists
 *   (e.g. user deleted it after the per-prayer override was set).
 * - anything else → built-in reciter at `./audio/athan-<id>.mp3`
 *
 * Centralises the URL construction so callers don't have to know about
 * the custom-reciter encoding or the streaming endpoint shape.
 */
export function resolveAthanSource(
  reciterId: string,
  customReciters: CustomReciter[] | undefined,
  apiUrl: string,
): AthanSource | null {
  if (!reciterId || reciterId === 'none') return null;

  const customRowId = parseCustomReciterId(reciterId);
  if (customRowId !== null) {
    const row = customReciters?.find((r) => r.id === customRowId);
    if (!row) return null; // referenced row got deleted — skip silently
    return {
      url: `${apiUrl}/api/custom-reciters/${row.id}/audio`,
      reciterId,
      displayName: row.name,
    };
  }

  // Built-in reciter (id like 'makkah', 'madina', ...)
  return {
    url: `./audio/athan-${reciterId}.mp3`,
    reciterId,
    displayName: reciterId,
  };
}
