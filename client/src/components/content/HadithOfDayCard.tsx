import { useState } from 'react';
import { Card } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Separator } from '@/components/ui/separator';
import { ScrollText, Loader2, AlertCircle, ChevronDown, Library } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import { useHadithOfDay } from '@/hooks/useContent';
import { HadithView } from './HadithView';
import { HadithCollectionDialog } from './HadithCollectionDialog';
import { cn } from '@/lib/cn';

/**
 * "Hadith of the day" home card. Shows the day's rotating hadith (Arabic +
 * translation), expands in place to reveal the explanation and references, and
 * offers a button into the browsable HadeethEnc collection. The daily pick is
 * server-side and deterministic.
 */
export function HadithOfDayCard() {
  const { t, lang } = useI18n();
  const { data, isLoading, isError, refetch } = useHadithOfDay(lang, true);
  const [expanded, setExpanded] = useState(false);
  const [browseOpen, setBrowseOpen] = useState(false);
  const uiRtl = lang === 'ar' || lang === 'ur';

  return (
    <Card className="flex flex-col gap-3 p-5">
      <div className="flex items-start justify-between gap-3">
        <div className="flex flex-col">
          <span className="text-xs uppercase tracking-[0.18em] text-muted-foreground">
            {t('hadith.ofday.title')}
          </span>
          <span className="text-sm text-muted-foreground">{t('hadith.ofday.subtitle')}</span>
        </div>
        <ScrollText className="h-4 w-4 shrink-0 text-primary" />
      </div>

      {isLoading && (
        <div className="flex items-center gap-2 text-sm text-muted-foreground">
          <Loader2 className="h-4 w-4 animate-spin" /> {t('content.loading')}
        </div>
      )}

      {isError && (
        <div className="flex flex-col items-start gap-2 rounded-md border border-destructive/40 bg-destructive/5 p-3 text-sm">
          <div className="flex items-center gap-2 text-destructive">
            <AlertCircle className="h-4 w-4" /> {t('content.error')}
          </div>
          <button
            type="button"
            onClick={() => refetch()}
            className="rounded-md border px-3 py-1 text-xs hover:bg-muted"
          >
            {t('content.retry')}
          </button>
        </div>
      )}

      {data && (
        <div className="rounded-md border bg-card/40 p-3">
          {!expanded ? (
            <div className="flex flex-col gap-2">
              <p dir="rtl" className="font-display text-right text-lg leading-loose line-clamp-3">
                {data.data.text}
              </p>
              {data.data.translation && lang !== 'ar' && (
                <p
                  dir={uiRtl ? 'rtl' : 'ltr'}
                  className={cn('line-clamp-2 text-xs text-muted-foreground', uiRtl && 'text-right')}
                >
                  {data.data.translation}
                </p>
              )}
            </div>
          ) : (
            <HadithView hadith={data} />
          )}
        </div>
      )}

      {data && (
        <div className="flex flex-wrap items-center gap-2">
          <Button
            size="sm"
            variant="outline"
            className="gap-1.5"
            onClick={() => setExpanded((v) => !v)}
          >
            {t('hadith.read_more')}
            <ChevronDown className={cn('h-3.5 w-3.5 transition-transform', expanded && 'rotate-180')} />
          </Button>
          <Button size="sm" variant="ghost" className="gap-1.5" onClick={() => setBrowseOpen(true)}>
            <Library className="h-3.5 w-3.5" />
            {t('hadith.browse.open')}
          </Button>
        </div>
      )}

      {!data && !isLoading && <Separator className="opacity-0" />}

      <HadithCollectionDialog open={browseOpen} onOpenChange={setBrowseOpen} />
    </Card>
  );
}
