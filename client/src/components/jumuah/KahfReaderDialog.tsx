import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription,
} from '@/components/ui/dialog';
import { BookOpen, Loader2, AlertCircle } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import { useKahf } from '@/hooks/useContent';
import { AyahList } from '@/components/content/AyahList';
import { ContentSourceLine } from '@/components/content/ContentSourceLine';

/**
 * In-app Surah Al-Kahf reader. Replaces the old quran.com deep link. Fetches
 * QuranEnc text via the loopback server (/api/content/kahf), renders the
 * Arabic alongside the chosen-language meaning with a per-ayah tafsir drawer,
 * and shows a persistent source line crediting QuranEnc.com, the translator,
 * and the version. RTL-correct: the Arabic column is always right-to-left
 * regardless of UI direction.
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

  // For an Arabic UI the "meaning" is itself Arabic (Tafsir al-Muyassar), and
  // Urdu is RTL too, so the meaning column is RTL for both; otherwise LTR.
  const meaningIsRtl = lang === 'ar' || lang === 'ur';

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
            <AyahList ayat={data.data} meaningIsRtl={meaningIsRtl} />
          </div>
        )}

        {data && <ContentSourceLine attribution={data.attribution} label={t('kahf.source')} />}
      </DialogContent>
    </Dialog>
  );
}
