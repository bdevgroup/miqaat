import { SurahOfDayCard } from './SurahOfDayCard';
import { HadithOfDayCard } from './HadithOfDayCard';

/**
 * The daily content row on the home layout: "Surah of the day" and "Hadith of
 * the day" side by side (stacked on narrow widths). Self-contained — each card
 * fetches lazily via the loopback content API and shows its own source line —
 * so any layout can drop it in with a single line and nothing in the
 * prayer-times path is touched.
 */
export function HomeContentRow() {
  return (
    <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
      <SurahOfDayCard />
      <HadithOfDayCard />
    </div>
  );
}
