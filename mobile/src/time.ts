/**
 * Time formatting helpers, built on luxon (same library the desktop uses for
 * formatting). Prayer times are computed as absolute instants (UTC) by `adhan`
 * and rendered in the location's civil timezone, so a London schedule reads
 * correctly even when the device clock is elsewhere.
 */
import { DateTime, Duration } from 'luxon';

/** Format an instant as HH:mm in the given IANA timezone. */
export function formatClock(at: Date, timeZone: string): string {
  return DateTime.fromJSDate(at).setZone(timeZone).toFormat('HH:mm');
}

/** Human countdown like "2h 14m" or "9m" between now and a future instant. */
export function formatCountdown(from: Date, to: Date): string {
  const ms = to.getTime() - from.getTime();
  if (ms <= 0) return '0m';
  const dur = Duration.fromMillis(ms).shiftTo('hours', 'minutes');
  const hours = Math.floor(dur.hours);
  const minutes = Math.floor(dur.minutes);
  if (hours > 0) return `${hours}h ${minutes}m`;
  return `${minutes}m`;
}

/** Today's date label in the location timezone, e.g. "Sat, 29 Nov". */
export function formatDateLabel(at: Date, timeZone: string, locale: string): string {
  return DateTime.fromJSDate(at)
    .setZone(timeZone)
    .setLocale(locale)
    .toFormat('ccc, dd LLL');
}
