/**
 * Prayer-time computation for mobile.
 *
 * This mirrors the DESKTOP canonical implementation at
 * `server/src/prayer-times/adhan-compute.ts` so that results match across
 * platforms: same `adhan` library (v4.4.3, pinned to the desktop version),
 * same Aladhan-method -> adhan parameter mapping, same madhab handling.
 *
 * When the shared logic is later unified (see README "Next steps"), this file
 * should be replaced by an import from the shared package rather than a copy.
 * It is kept deliberately small and dependency-free (only `adhan`) so that it
 * ports cleanly into that shared module.
 */
import * as adhan from 'adhan';

export const PRAYER_ORDER = [
  'fajr',
  'sunrise',
  'dhuhr',
  'asr',
  'maghrib',
  'isha',
] as const;

export type PrayerName = (typeof PRAYER_ORDER)[number];

export type PrayerTimes = Record<PrayerName, Date>;

export interface ComputeOptions {
  lat: number;
  lng: number;
  date: Date;
  /** Aladhan calculation-method id. See https://aladhan.com/calculation-methods */
  method: number;
  /** 0 = Shafi/Maliki/Hanbali, 1 = Hanafi */
  madhab: number;
  /** Custom twilight angles, only applied when `method === 0`. */
  customFajrAngle?: number;
  customIshaAngle?: number;
  customIshaInterval?: number;
}

/**
 * Aladhan method ids -> adhan CalculationParameters. Identical mapping to the
 * desktop server so the two clients never disagree.
 */
function paramsForAladhanMethod(methodId: number): adhan.CalculationParameters {
  switch (methodId) {
    case 0:
      return adhan.CalculationMethod.Other();
    case 1:
      return adhan.CalculationMethod.Karachi();
    case 2:
      return adhan.CalculationMethod.NorthAmerica();
    case 3:
      return adhan.CalculationMethod.MuslimWorldLeague();
    case 4:
      return adhan.CalculationMethod.UmmAlQura();
    case 5:
      return adhan.CalculationMethod.Egyptian();
    case 7: {
      const p = adhan.CalculationMethod.Other();
      p.fajrAngle = 16;
      p.ishaAngle = 14;
      p.maghribAngle = 4;
      return p;
    }
    case 8:
      return adhan.CalculationMethod.Dubai();
    case 9:
      return adhan.CalculationMethod.Kuwait();
    case 10:
      return adhan.CalculationMethod.Qatar();
    case 11:
      return adhan.CalculationMethod.Singapore();
    case 12:
      return adhan.CalculationMethod.Tehran();
    case 13:
      return adhan.CalculationMethod.Turkey();
    case 15:
      return adhan.CalculationMethod.MoonsightingCommittee();
    default:
      return adhan.CalculationMethod.MuslimWorldLeague();
  }
}

export function computePrayerTimes(opts: ComputeOptions): PrayerTimes {
  const coords = new adhan.Coordinates(opts.lat, opts.lng);
  const params = paramsForAladhanMethod(opts.method);

  if (opts.method === 0) {
    if (typeof opts.customFajrAngle === 'number' && !Number.isNaN(opts.customFajrAngle)) {
      params.fajrAngle = opts.customFajrAngle;
    }
    if (typeof opts.customIshaAngle === 'number' && !Number.isNaN(opts.customIshaAngle)) {
      params.ishaAngle = opts.customIshaAngle;
    }
    if (
      typeof opts.customIshaInterval === 'number' &&
      !Number.isNaN(opts.customIshaInterval) &&
      opts.customIshaInterval > 0
    ) {
      params.ishaInterval = opts.customIshaInterval;
    }
  }

  params.madhab = opts.madhab === 1 ? adhan.Madhab.Hanafi : adhan.Madhab.Shafi;

  const t = new adhan.PrayerTimes(coords, opts.date, params);
  return {
    fajr: t.fajr,
    sunrise: t.sunrise,
    dhuhr: t.dhuhr,
    asr: t.asr,
    maghrib: t.maghrib,
    isha: t.isha,
  };
}

export interface NextPrayer {
  name: PrayerName;
  at: Date;
  /** The prayer currently in effect (the most recently passed), or null before Fajr. */
  currentName: PrayerName | null;
}

/**
 * Given today's times and the current moment, return the next upcoming prayer.
 * Mirrors the desktop `useNextPrayer` logic: if every prayer has passed, the
 * next is tomorrow's Fajr and the current prayer is Isha.
 */
export function nextPrayer(times: PrayerTimes, now: Date): NextPrayer {
  for (let i = 0; i < PRAYER_ORDER.length; i++) {
    const name = PRAYER_ORDER[i]!;
    const at = times[name];
    if (at.getTime() > now.getTime()) {
      return {
        name,
        at,
        currentName: i > 0 ? PRAYER_ORDER[i - 1]! : null,
      };
    }
  }
  // All of today's prayers have passed -> next is tomorrow's Fajr.
  const tomorrowFajr = new Date(times.fajr);
  tomorrowFajr.setDate(tomorrowFajr.getDate() + 1);
  return { name: 'fajr', at: tomorrowFajr, currentName: 'isha' };
}
