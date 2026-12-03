#!/usr/bin/env node
/**
 * Generate golden parity fixtures for the iOS app's prayer-time port.
 *
 * Runs the desktop canonical computation (adhan-js, same library and version the
 * desktop server uses) over a matrix of city x method x date x madhab, and
 * writes the resulting UTC instants. The iOS parity test
 * (ios/MiqaatTests/PrayerParityTests.swift) recomputes the same matrix with the
 * Adhan Swift library and asserts it matches these values to the minute.
 *
 * The mapping below is a line-for-line mirror of
 * server/src/prayer-times/adhan-compute.ts (paramsForAladhanMethod + overrides).
 * Keep them in sync.
 *
 * MUST be run with TZ=UTC so adhan-js reads the same calendar day the Swift side
 * passes as a UTC DateComponents:
 *
 *   TZ=UTC node scripts/gen-ios-parity-fixtures.mjs > ios/MiqaatTests/Fixtures/parity-fixtures.json
 */
import pkg from 'adhan';
const { CalculationMethod, Coordinates, PrayerTimes, Madhab } = pkg;

function paramsForAladhanMethod(methodId) {
  switch (methodId) {
    case 0: return CalculationMethod.Other();
    case 1: return CalculationMethod.Karachi();
    case 2: return CalculationMethod.NorthAmerica();
    case 3: return CalculationMethod.MuslimWorldLeague();
    case 4: return CalculationMethod.UmmAlQura();
    case 5: return CalculationMethod.Egyptian();
    case 7: {
      const p = CalculationMethod.Other();
      p.fajrAngle = 16; p.ishaAngle = 14; p.maghribAngle = 4;
      return p;
    }
    case 8: return CalculationMethod.Dubai();
    case 9: return CalculationMethod.Kuwait();
    case 10: return CalculationMethod.Qatar();
    case 11: return CalculationMethod.Singapore();
    case 12: return CalculationMethod.Tehran();
    case 13: return CalculationMethod.Turkey();
    case 15: return CalculationMethod.MoonsightingCommittee();
    default: return CalculationMethod.MuslimWorldLeague();
  }
}

function compute({ lat, lng, date, method, madhab, customFajrAngle, customIshaAngle, customIshaInterval }) {
  const coords = new Coordinates(lat, lng);
  const params = paramsForAladhanMethod(method);
  if (method === 0) {
    if (typeof customFajrAngle === 'number') params.fajrAngle = customFajrAngle;
    if (typeof customIshaAngle === 'number') params.ishaAngle = customIshaAngle;
    if (typeof customIshaInterval === 'number' && customIshaInterval > 0) params.ishaInterval = customIshaInterval;
  }
  params.madhab = madhab === 1 ? Madhab.Hanafi : Madhab.Shafi;
  const t = new PrayerTimes(coords, date, params);
  return {
    fajr: t.fajr.toISOString(), sunrise: t.sunrise.toISOString(), dhuhr: t.dhuhr.toISOString(),
    asr: t.asr.toISOString(), maghrib: t.maghrib.toISOString(), isha: t.isha.toISOString(),
  };
}

const CITIES = [
  { city: 'Makkah',   lat: 21.4225,  lng: 39.8262 },
  { city: 'London',   lat: 51.5072,  lng: -0.1276 },
  { city: 'NYC',      lat: 40.7128,  lng: -74.0060 },
  { city: 'Jakarta',  lat: -6.2088,  lng: 106.8456 },
  { city: 'Istanbul', lat: 41.0082,  lng: 28.9784 },
];

// method configs (include the overridden method 7 and both custom-method paths).
const METHODS = [
  { method: 1 }, { method: 2 }, { method: 3 }, { method: 4 }, { method: 5 },
  { method: 7 }, { method: 8 }, { method: 9 }, { method: 10 }, { method: 11 },
  { method: 12 }, { method: 13 }, { method: 15 },
  { method: 0, customFajrAngle: 18, customIshaAngle: 17 },
  { method: 0, customFajrAngle: 18, customIshaInterval: 90 },
];

const DATES = ['2026-03-20', '2026-06-21', '2026-12-21'];
const MADHABS = [0, 1];

const out = [];
for (const c of CITIES) {
  for (const m of METHODS) {
    for (const date of DATES) {
      for (const madhab of MADHABS) {
        const times = compute({
          lat: c.lat, lng: c.lng, date: new Date(`${date}T12:00:00Z`),
          method: m.method, madhab,
          customFajrAngle: m.customFajrAngle, customIshaAngle: m.customIshaAngle, customIshaInterval: m.customIshaInterval,
        });
        out.push({
          city: c.city, lat: c.lat, lng: c.lng, date, method: m.method, madhab,
          customFajrAngle: m.customFajrAngle ?? null,
          customIshaAngle: m.customIshaAngle ?? null,
          customIshaInterval: m.customIshaInterval ?? null,
          times,
        });
      }
    }
  }
}

process.stdout.write(JSON.stringify(out, null, 2) + '\n');
