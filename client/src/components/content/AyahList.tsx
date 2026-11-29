import type { Ayah } from '@/hooks/useContent';
import { cn } from '@/lib/cn';
import { TafsirDrawer } from './TafsirDrawer';

/**
 * Renders a list of ayat (Arabic + chosen-language meaning) with a per-ayah
 * tafsir drawer. Shared by the Al-Kahf reader and the Surah-of-the-day reader
 * so both get identical RTL handling and the tafsir expander. The Arabic
 * column is always RTL regardless of UI direction; the meaning follows the UI
 * language (RTL for Arabic/Urdu).
 */
export function AyahList({
  ayat,
  meaningIsRtl,
}: {
  ayat: Ayah[];
  meaningIsRtl: boolean;
}) {
  return (
    <ol className="divide-y">
      {ayat.map((ayah) => (
        <li key={ayah.aya} className="flex flex-col gap-2 p-4">
          <div className="flex items-center gap-2">
            <span className="flex h-6 min-w-6 items-center justify-center rounded-full bg-primary/15 px-1.5 text-xs font-semibold tabular-nums text-primary">
              {ayah.aya}
            </span>
          </div>
          <p dir="rtl" className="font-display text-right text-2xl leading-loose">
            {ayah.arabic}
          </p>
          <p
            dir={meaningIsRtl ? 'rtl' : 'ltr'}
            className={cn(
              'text-sm leading-relaxed text-muted-foreground',
              meaningIsRtl && 'text-right',
            )}
          >
            {ayah.translation}
          </p>
          <TafsirDrawer sura={ayah.sura} aya={ayah.aya} />
        </li>
      ))}
    </ol>
  );
}
