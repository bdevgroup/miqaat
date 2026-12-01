import { useState, useMemo } from 'react';
import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription,
} from '@/components/ui/dialog';
import { Sunrise, Sunset, Loader2, AlertCircle, Info } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import { useLibraryItems, useLibraryItem } from '@/hooks/useContent';
import { LibraryItemView } from './LibraryItemView';
import { cn } from '@/lib/cn';

type Period = 'morning' | 'evening';

/**
 * Morning/evening adhkar surface (the ROADMAP's Hisn al-Muslim goal), Phase 3.
 *
 * It is SOURCED from the IslamHouse library rather than hand-assembled: it looks
 * up "Hisn al-Muslim (Fortress of the Muslim)" in the books list for the current
 * language and surfaces that real, credited item (its description, PDF, and any
 * audio) through the shared LibraryItemView.
 *
 * What is PLACEHOLDER (clearly marked below): the structured, per-dhikr
 * morning/evening breakdown with counters. The IslamHouse v3 API serves the
 * collection as a book (PDF), not as individual tagged morning/evening entries,
 * so that structure cannot be built from the API this phase. The morning/evening
 * toggle and the note make this explicit; the sourced book is fully real.
 */
export function AdhkarDialog({
  open,
  onOpenChange,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const { t, lang } = useI18n();
  const uiRtl = lang === 'ar' || lang === 'ur';
  const [period, setPeriod] = useState<Period>('morning');

  // Find the Hisn al-Muslim book in the library (books, current language).
  const books = useLibraryItems(lang, 'books', open);
  const hisnId = useMemo(() => {
    const match = books.data?.find((b) => /hisn|fortress|حصن|قلعہ|forteresse/i.test(b.title));
    return match?.id ?? null;
  }, [books.data]);
  const hisn = useLibraryItem(lang, hisnId, open && hisnId !== null);

  function handleOpenChange(next: boolean) {
    if (!next) setPeriod('morning');
    onOpenChange(next);
  }

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent className="flex max-h-[85vh] max-w-2xl flex-col gap-4 overflow-hidden">
        <DialogHeader className="shrink-0">
          <DialogTitle className="flex items-center gap-2 font-display text-2xl">
            {period === 'morning' ? (
              <Sunrise className="h-5 w-5 text-primary" />
            ) : (
              <Sunset className="h-5 w-5 text-primary" />
            )}
            {t('adhkar.title')}
          </DialogTitle>
          <DialogDescription>{t('adhkar.subtitle')}</DialogDescription>
        </DialogHeader>

        {/* Morning / evening toggle */}
        <div className="flex shrink-0 gap-1.5">
          {(['morning', 'evening'] as const).map((p) => (
            <button
              key={p}
              type="button"
              onClick={() => setPeriod(p)}
              className={cn(
                'inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs',
                period === p
                  ? 'border-primary bg-primary/10 text-foreground'
                  : 'text-muted-foreground hover:bg-muted',
              )}
            >
              {p === 'morning' ? <Sunrise className="h-3.5 w-3.5" /> : <Sunset className="h-3.5 w-3.5" />}
              {t(`adhkar.${p}`)}
            </button>
          ))}
        </div>

        <div className="min-h-0 flex-1 overflow-auto">
          <div className="flex flex-col gap-4">
            {/* Placeholder notice — the structured per-dhikr list is not yet
                buildable from the source API; this is explicit, not silent. */}
            <div
              className={cn(
                'flex items-start gap-2 rounded-md border border-primary/30 bg-primary/5 p-3 text-xs leading-relaxed text-muted-foreground',
                uiRtl && 'text-right',
              )}
              dir={uiRtl ? 'rtl' : 'ltr'}
            >
              <Info className="mt-0.5 h-3.5 w-3.5 shrink-0 text-primary" />
              <span>{t(period === 'morning' ? 'adhkar.placeholder.morning' : 'adhkar.placeholder.evening')}</span>
            </div>

            {/* The real, sourced Hisn al-Muslim item */}
            {books.isLoading && (
              <div className="flex items-center gap-2 p-2 text-sm text-muted-foreground">
                <Loader2 className="h-4 w-4 animate-spin" /> {t('content.loading')}
              </div>
            )}

            {!books.isLoading && hisnId === null && (
              <p className={cn('text-sm text-muted-foreground', uiRtl && 'text-right')} dir={uiRtl ? 'rtl' : 'ltr'}>
                {t('adhkar.not_found')}
              </p>
            )}

            {hisnId !== null && (
              <div className="rounded-md border bg-card/40 p-4">
                {hisn.isLoading && (
                  <div className="flex items-center gap-2 text-sm text-muted-foreground">
                    <Loader2 className="h-4 w-4 animate-spin" /> {t('content.loading')}
                  </div>
                )}
                {hisn.isError && (
                  <div className="flex items-center gap-2 text-sm text-destructive">
                    <AlertCircle className="h-4 w-4" /> {t('content.error')}
                  </div>
                )}
                {hisn.data && <LibraryItemView item={hisn.data} />}
              </div>
            )}
          </div>
        </div>
      </DialogContent>
    </Dialog>
  );
}
