import { useI18n } from '@/i18n/useI18n';
import type { Attribution } from '@/hooks/useContent';

/**
 * Persistent, non-dismissable attribution line, shared by every content
 * surface (Quran reader, tafsir drawer, hadith card). Required by IslamHouse's
 * credit-only terms: cite the platform, the author/translator/publisher, and
 * the version. Kept in one place so the credit treatment is identical
 * everywhere and can never drift out of sync.
 */
export function ContentSourceLine({
  attribution,
  label,
  className,
}: {
  attribution: Attribution;
  /** Override the leading label (defaults to a generic "Source"). */
  label?: string;
  className?: string;
}) {
  const { t } = useI18n();
  const who =
    attribution.translator ?? attribution.author ?? attribution.publisher;
  const version = attribution.version != null ? `v${attribution.version}` : null;
  const parts = [who, version].filter(Boolean).join(' · ');

  return (
    <p
      className={
        'shrink-0 text-[11px] leading-snug text-muted-foreground ' + (className ?? '')
      }
    >
      {label ?? t('content.source')}:{' '}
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
