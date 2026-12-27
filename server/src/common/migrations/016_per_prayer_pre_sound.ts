/**
 * Per-prayer pre-alert sound overrides. Empty string means "use the default
 * OS notification chime"; otherwise a built-in reciter id (makkah/madina/
 * alaqsa/egypt) is played as the reminder. No `pre_sound_sunrise` — sunrise
 * never plays an athan, mirroring the reciter_* overrides (migration 005).
 */
export const migration016PerPrayerPreSound = {
  version: 16,
  up(db: any) {
    const now = Date.now();
    const keys = [
      'pre_sound_fajr',
      'pre_sound_dhuhr',
      'pre_sound_asr',
      'pre_sound_maghrib',
      'pre_sound_isha',
    ];
    const stmt = db.prepare(
      `INSERT OR IGNORE INTO settings (key, value, updated_at) VALUES (?, ?, ?)`,
    );
    for (const key of keys) stmt.run(key, '', now);
  },
};
