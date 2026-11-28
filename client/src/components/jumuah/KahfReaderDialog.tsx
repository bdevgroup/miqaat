import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription,
} from '@/components/ui/dialog';
import { BookOpen, Loader2, AlertCircle } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import { useKahf, type Attribution } from '@/hooks/useContent';
import { cn } from '@/lib/cn';

/**
 * In-app Surah Al-Kahf reader. Replaces the old quran.com deep link. Fetches
 * QuranEnc text via the loopback server (/api/content/kahf), renders the
 * Arabic alongside the chosen-language meaning, and shows a persistent source
 * line crediting QuranEnc.com, the translator, and the version. RTL-correct:
 * the Arabic column is always right-to-left regardless of UI direction.
 */
export function KahfReaderDialog({
  open,
  onOpenChange,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const { t, lang } = useI18n();
  const { data, isLoading, isError, refetch } = useKahf(lang, open);

  // For an Arabic UI the "meaning" is itself Arabic (Tafsir al-Muyassar),
  // so the two columns are both RTL; otherwise the meaning follows the UI.
  const meaningIsRtl = lang === 'ar';

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="flex max-h-[85vh] max-w-2xl flex-col gap-4 overflow-hidden">
        <DialogHeader className="shrink-0">
          <DialogTitle className="flex items-center gap-2 font-display text-2xl">
            <BookOpen className="h-5 w-5 text-primary" />
            {t('jumuah.kahf.title')}
          </DialogTitle>
          <DialogDescription>{t('jumuah.kahf.subtitle')}</DialogDescription>
        </DialogHeader>

        {isLoading && (
          <div className="flex shrink-0 items-center gap-2 text-sm text-muted-foreground">
            <Loader2 className="h-4 w-4 animate-spin" /> {t('kahf.loading')}
          </div>
        )}

        {isError && (
          <div className="flex shrink-0 flex-col items-start gap-2 rounded-md border border-destructive/40 bg-destructive/5 p-4 text-sm">
            <div className="flex items-center gap-2 text-destructive">
              <AlertCircle className="h-4 w-4" /> {t('kahf.error')}
            </div>
            <button
              type="button"
              onClick={() => refetch()}
              className="rounded-md border px-3 py-1 text-xs hover:bg-muted"
            >
              {t('kahf.retry')}
            </button>
          </div>
        )}

        {data && (
          <div className="min-h-0 flex-1 overflow-auto rounded-md border bg-card/40">
            <ol className="divide-y">
              {data.data.map((ayah) => (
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
                </li>
              ))}
            </ol>
          </div>
        )}

        {data && <SourceLine attribution={data.attribution} />}
      </DialogContent>
    </Dialog>
  );
}

/** Persistent, non-dismissable attribution line. Required by IslamHouse's
 *  credit-only terms: cite the platform, the translator, and the version. */
function SourceLine({ attribution }: { attribution: Attribution }) {
  const { t } = useI18n();
  const who = attribution.translator ?? attribution.author ?? attribution.publisher;
  const version = attribution.version != null ? `v${attribution.version}` : null;
  const parts = [who, version].filter(Boolean).join(' · ');

  return (
    <p className="shrink-0 text-[11px] leading-snug text-muted-foreground">
      {t('kahf.source')}:{' '}
      <a
        href={attribution.sourceUrl}
        target="_blank"
        rel="noopener noreferrer"
        className="underline underline-offset-2 hover:text-foreground"
      >
        {attribution.platform}
      </a>
      {parts ? ` · ${parts}` : ''}
    </p>
  );
}
