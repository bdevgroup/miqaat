import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription,
} from '@/components/ui/dialog';
import { BookOpen, Loader2, AlertCircle } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import { useSurah } from '@/hooks/useContent';
import { AyahList } from './AyahList';
import { ContentSourceLine } from './ContentSourceLine';

/**
 * Generic in-app surah reader for any surah number. Same shape as the Al-Kahf
 * reader (Arabic + meaning + per-ayah tafsir + source line); used by the
 * "Surah of the day" card. Fetches lazily via /api/content/surah/:n once open.
 */
export function SurahReaderDialog({
  open,
  onOpenChange,
  sura,
  title,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  sura: number;
  title: string;
}) {
  const { t, lang } = useI18n();
  const { data, isLoading, isError, refetch } = useSurah(lang, sura, open);
  const meaningIsRtl = lang === 'ar' || lang === 'ur';

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="flex max-h-[85vh] max-w-2xl flex-col gap-4 overflow-hidden">
        <DialogHeader className="shrink-0">
          <DialogTitle className="flex items-center gap-2 font-display text-2xl">
            <BookOpen className="h-5 w-5 text-primary" />
            {title}
          </DialogTitle>
          <DialogDescription>
            {t('surahday.surah')} {sura}
          </DialogDescription>
        </DialogHeader>

        {isLoading && (
          <div className="flex shrink-0 items-center gap-2 text-sm text-muted-foreground">
            <Loader2 className="h-4 w-4 animate-spin" /> {t('content.loading')}
          </div>
        )}

        {isError && (
          <div className="flex shrink-0 flex-col items-start gap-2 rounded-md border border-destructive/40 bg-destructive/5 p-4 text-sm">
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
          <div className="min-h-0 flex-1 overflow-auto rounded-md border bg-card/40">
            <AyahList ayat={data.data} meaningIsRtl={meaningIsRtl} />
          </div>
        )}

        {data && <ContentSourceLine attribution={data.attribution} />}
      </DialogContent>
    </Dialog>
  );
}
