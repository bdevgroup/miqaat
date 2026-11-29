import { useState } from 'react';
import { BookText, ChevronDown, Loader2, AlertCircle } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import { useTafsir } from '@/hooks/useContent';
import { ContentSourceLine } from './ContentSourceLine';
import { cn } from '@/lib/cn';

/**
 * Per-ayah tafsir expander. Collapsed by default; opening it is what triggers
 * the one lazy fetch (cache-first + offline on the server). Tafsir is served
 * by passage, so the drawer labels the covered verse range honestly and shows
 * a persistent source line. RTL-correct: tafsir text follows its served
 * language direction (As-Saadi is Arabic/Urdu/… — mostly RTL).
 */
export function TafsirDrawer({ sura, aya }: { sura: number; aya: number }) {
  const { t, lang } = useI18n();
  const [open, setOpen] = useState(false);
  const { data, isLoading, isError, refetch } = useTafsir(lang, sura, aya, open);

  // The served tafsir language drives direction; default to RTL since the
  // As-Saadi fallback is Arabic. The attribution carries the real language.
  const servedLang = data?.attribution.language ?? (lang === 'ur' || lang === 'ar' ? lang : 'ar');
  const isRtl = servedLang === 'ar' || servedLang === 'ur' || servedLang === 'fa';

  return (
    <div className="flex flex-col gap-2">
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        aria-expanded={open}
        className="inline-flex items-center gap-1.5 self-start rounded-md border px-2 py-1 text-xs text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
      >
        <BookText className="h-3.5 w-3.5" />
        {open ? t('tafsir.hide') : t('tafsir.open')}
        <ChevronDown
          className={cn('h-3.5 w-3.5 transition-transform', open && 'rotate-180')}
        />
      </button>

      {open && (
        <div className="rounded-md border bg-muted/30 p-3">
          {isLoading && (
            <div className="flex items-center gap-2 text-xs text-muted-foreground">
              <Loader2 className="h-3.5 w-3.5 animate-spin" /> {t('content.loading')}
            </div>
          )}

          {isError && (
            <div className="flex flex-col items-start gap-2 text-xs">
              <div className="flex items-center gap-2 text-destructive">
                <AlertCircle className="h-3.5 w-3.5" /> {t('content.error')}
              </div>
              <button
                type="button"
                onClick={() => refetch()}
                className="rounded-md border px-2 py-0.5 text-[11px] hover:bg-muted"
              >
                {t('content.retry')}
              </button>
            </div>
          )}

          {data && (
            <div className="flex flex-col gap-2">
              <div className="text-[10px] uppercase tracking-[0.14em] text-muted-foreground">
                {t('tafsir.title')} ·{' '}
                {data.data.fromAya === data.data.toAya
                  ? `${t('tafsir.verse')} ${data.data.fromAya}`
                  : `${t('tafsir.verses')} ${data.data.fromAya}–${data.data.toAya}`}
              </div>
              <p
                dir={isRtl ? 'rtl' : 'ltr'}
                className={cn(
                  'whitespace-pre-line text-sm leading-relaxed text-foreground/90',
                  isRtl && 'text-right',
                )}
              >
                {data.data.text}
              </p>
              <ContentSourceLine attribution={data.attribution} />
            </div>
          )}
        </div>
      )}
    </div>
  );
}
