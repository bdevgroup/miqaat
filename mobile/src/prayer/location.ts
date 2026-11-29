/**
 * Location + calculation settings.
 *
 * For this scaffold the location is HARDCODED. Device geolocation (via
 * `expo-location`) and a location picker come later — see README "Next steps".
 * Each preset carries a sensible default calculation method for its region.
 */
export interface LocationPreset {
  id: string;
  city: string;
  country: string;
  lat: number;
  lng: number;
  /** Aladhan calculation-method id. */
  method: number;
  /** 0 = Shafi/Maliki/Hanbali, 1 = Hanafi */
  madhab: number;
  /** IANA timezone, used for formatting the prayer times in local civil time. */
  timeZone: string;
}

export const LOCATION_PRESETS: LocationPreset[] = [
  {
    id: 'mecca',
    city: 'Mecca',
    country: 'Saudi Arabia',
    lat: 21.4225,
    lng: 39.8262,
    method: 4, // Umm al-Qura
    madhab: 0,
    timeZone: 'Asia/Riyadh',
  },
  {
    id: 'london',
    city: 'London',
    country: 'United Kingdom',
    lat: 51.5074,
    lng: -0.1278,
    method: 3, // Muslim World League
    madhab: 0,
    timeZone: 'Europe/London',
  },
];

/** The default location until geolocation is wired up. */
export const DEFAULT_LOCATION: LocationPreset = LOCATION_PRESETS[0]!;
