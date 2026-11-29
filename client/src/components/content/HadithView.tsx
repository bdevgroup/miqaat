import { useI18n } from '@/i18n/useI18n';
import type { AttributedHadith } from '@/hooks/useContent';
import { ContentSourceLine } from './ContentSourceLine';
import { cn } from '@/lib/cn';

/**
 * Full hadith rendering, shared by the "Hadith of the day" card and the
 * browsable collection. Shows the Arabic text (always RTL), the chosen-language
 * translation, the explanation, the grade, references, and a persistent
 * HadeethEnc source line. The translation/explanation columns follow the UI
 * language direction (RTL for Arabic/Urdu).
 */
export function HadithView({ hadith }: { hadith: AttributedHadith }) {
  const { t, lang } = useI18n();
  const uiRtl = lang === 'ar' || lang === 'ur';
  const { data } = hadith;

  return (
    <div className="flex flex-col gap-3">
      {data.title && (
        <h3 className={cn('text-sm font-semibold', uiRtl && 'text-right')} dir={uiRtl ? 'rtl' : 'ltr'}>
          {data.title}
        </h3>
      )}

      {data.text && (
        <p dir="rtl" className="font-display text-right text-xl leading-loose">
          {data.text}
        </p>
      )}

      {data.translation && lang !== 'ar' && (
        <p
          dir={uiRtl ? 'rtl' : 'ltr'}
          className={cn('text-sm leading-relaxed text-foreground/90', uiRtl && 'text-right')}
        >
          {data.translation}
        </p>
      )}

      {data.explanation && (
        <div className="rounded-md border bg-muted/30 p-3">
          <div className="text-[10px] uppercase tracking-[0.14em] text-muted-foreground">
            {t('hadith.explanation')}
          </div>
          <p
            dir={uiRtl ? 'rtl' : 'ltr'}
            className={cn('mt-1 whitespace-pre-line text-sm leading-relaxed', uiRtl && 'text-right')}
          >
            {data.explanation}
          </p>
        </div>
      )}

      {data.grade && (
        <p className={cn('text-xs text-muted-foreground', uiRtl && 'text-right')} dir={uiRtl ? 'rtl' : 'ltr'}>
          <span className="font-semibold">{t('hadith.grade')}:</span> {data.grade}
        </p>
      )}

      {data.references.length > 0 && (
        <div className={cn('text-xs text-muted-foreground', uiRtl && 'text-right')} dir={uiRtl ? 'rtl' : 'ltr'}>
          <div className="font-semibold">{t('hadith.references')}</div>
          <ul className="mt-1 list-inside list-disc space-y-0.5">
            {data.references.map((ref, i) => (
              <li key={i}>{ref}</li>
            ))}
          </ul>
        </div>
      )}

      <ContentSourceLine attribution={hadith.attribution} />
    </div>
  );
}
