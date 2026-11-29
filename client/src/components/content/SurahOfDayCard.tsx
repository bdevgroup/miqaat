import { useState } from 'react';
import { Card } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { BookOpen, Loader2 } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import { useSurahOfDay } from '@/hooks/useContent';
import { SurahReaderDialog } from './SurahReaderDialog';
import { ContentSourceLine } from './ContentSourceLine';

/**
 * "Surah of the day" home card. Shows the day's rotating short surah (Arabic
 * first ayah as a teaser) and opens the full reader on demand. The daily pick
 * is server-side and deterministic, so every surface agrees on today's surah.
 */
export function SurahOfDayCard() {
  const { t, lang } = useI18n();
  const { data, isLoading } = useSurahOfDay(lang, true);
  const [open, setOpen] = useState(false);

  const teaser = data?.data[0];
  const meaningIsRtl = lang === 'ar' || lang === 'ur';

  return (
    <Card className="flex flex-col gap-3 p-5">
      <div className="flex items-start justify-between gap-3">
        <div className="flex flex-col">
          <span className="text-xs uppercase tracking-[0.18em] text-muted-foreground">
            {t('surahday.title')}
          </span>
          <span className="text-sm text-muted-foreground">{t('surahday.subtitle')}</span>
        </div>
        <BookOpen className="h-4 w-4 shrink-0 text-primary" />
      </div>

      {isLoading && (
        <div className="flex items-center gap-2 text-sm text-muted-foreground">
          <Loader2 className="h-4 w-4 animate-spin" /> {t('content.loading')}
        </div>
      )}

      {data && (
        <>
          <div className="rounded-md border bg-card/40 p-3">
            <div className="text-xs text-muted-foreground">
              {t('surahday.surah')} {data.sura}
            </div>
            {teaser && (
              <>
                <p dir="rtl" className="mt-1 font-display text-right text-xl leading-loose">
                  {teaser.arabic}
                </p>
                {teaser.translation && (
                  <p
                    dir={meaningIsRtl ? 'rtl' : 'ltr'}
                    className={
                      'mt-1 line-clamp-2 text-xs text-muted-foreground ' +
                      (meaningIsRtl ? 'text-right' : '')
                    }
                  >
                    {teaser.translation}
                  </p>
                )}
              </>
            )}
          </div>
          <Button
            size="sm"
            variant="outline"
            className="gap-2 self-start"
            onClick={() => setOpen(true)}
          >
            <BookOpen className="h-3.5 w-3.5" />
            {t('surahday.open')}
          </Button>
          <ContentSourceLine attribution={data.attribution} />
          <SurahReaderDialog
            open={open}
            onOpenChange={setOpen}
            sura={data.sura}
            title={`${t('surahday.surah')} ${data.sura}`}
          />
        </>
      )}
    </Card>
  );
}
