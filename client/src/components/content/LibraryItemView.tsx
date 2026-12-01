import { FileText, Headphones, Download, PlayCircle } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import type { AttributedLibraryItem, LibraryAttachment } from '@/hooks/useContent';
import { ContentSourceLine } from './ContentSourceLine';
import { cn } from '@/lib/cn';

/**
 * Renders one IslamHouse library item: its title, a plain-text description, any
 * audio attachments as inline players, and any document attachments (PDF, etc.)
 * as "open" links. Every item carries a persistent IslamHouse source line
 * (platform + author/publisher), as the credit-only terms require. RTL-correct:
 * text follows the UI language direction.
 *
 * The description may contain source HTML (kept verbatim upstream, per the
 * do-not-alter policy); here we strip tags for a safe, readable rendering
 * rather than injecting HTML into the DOM.
 */
export function LibraryItemView({ item }: { item: AttributedLibraryItem }) {
  const { t, lang } = useI18n();
  const uiRtl = lang === 'ar' || lang === 'ur';
  const { data } = item;

  const audio = data.attachments.filter((a) => a.kind === 'audio');
  const docs = data.attachments.filter((a) => a.kind !== 'audio');
  const description = stripHtml(data.description);

  return (
    <div className="flex flex-col gap-3">
      <h3 className={cn('text-base font-semibold', uiRtl && 'text-right')} dir={uiRtl ? 'rtl' : 'ltr'}>
        {data.title}
      </h3>

      {(data.author || data.publisher) && (
        <p className={cn('text-xs text-muted-foreground', uiRtl && 'text-right')} dir={uiRtl ? 'rtl' : 'ltr'}>
          {[data.author, data.publisher].filter(Boolean).join(' · ')}
        </p>
      )}

      {description && (
        <p
          dir={uiRtl ? 'rtl' : 'ltr'}
          className={cn('whitespace-pre-line text-sm leading-relaxed text-foreground/90', uiRtl && 'text-right')}
        >
          {description}
        </p>
      )}

      {audio.length > 0 && (
        <div className="flex flex-col gap-2">
          <div className="flex items-center gap-1.5 text-[10px] uppercase tracking-[0.14em] text-muted-foreground">
            <Headphones className="h-3.5 w-3.5" /> {t('library.listen')}
          </div>
          {audio.map((a, i) => (
            <AudioAttachment key={a.url} attachment={a} index={i} />
          ))}
        </div>
      )}

      {docs.length > 0 && (
        <div className="flex flex-col gap-2">
          <div className="flex items-center gap-1.5 text-[10px] uppercase tracking-[0.14em] text-muted-foreground">
            <FileText className="h-3.5 w-3.5" /> {t('library.read')}
          </div>
          {docs.map((a) => (
            <a
              key={a.url}
              href={a.url}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center justify-between gap-2 rounded-md border bg-card/40 p-2.5 text-sm hover:bg-muted"
            >
              <span className="inline-flex items-center gap-2">
                <Download className="h-4 w-4 shrink-0 text-primary" />
                {a.label || t(`library.kind.${a.kind}`)}
              </span>
              {a.sizeLabel && <span className="text-xs text-muted-foreground">{a.sizeLabel}</span>}
            </a>
          ))}
        </div>
      )}

      {data.attachments.length === 0 && (
        <p className={cn('text-sm text-muted-foreground', uiRtl && 'text-right')} dir={uiRtl ? 'rtl' : 'ltr'}>
          {t('library.no_attachments')}
        </p>
      )}

      <ContentSourceLine attribution={item.attribution} />
    </div>
  );
}

/** A single audio attachment with a native, offline-friendly player. */
function AudioAttachment({ attachment, index }: { attachment: LibraryAttachment; index: number }) {
  const { t } = useI18n();
  return (
    <div className="flex flex-col gap-1.5 rounded-md border bg-card/40 p-2.5">
      <div className="flex items-center justify-between gap-2 text-sm">
        <span className="inline-flex items-center gap-2 truncate">
          <PlayCircle className="h-4 w-4 shrink-0 text-primary" />
          <span className="truncate">{attachment.label || `${t('library.kind.audio')} ${index + 1}`}</span>
        </span>
        {attachment.sizeLabel && (
          <span className="shrink-0 text-xs text-muted-foreground">{attachment.sizeLabel}</span>
        )}
      </div>
      {/* Native controls: keyboard-accessible, no extra deps, works offline once
          cached by the OS. dir=ltr because media transport controls are LTR. */}
      <audio controls preload="none" src={attachment.url} dir="ltr" className="w-full">
        <track kind="captions" />
      </audio>
    </div>
  );
}

/** Strip HTML tags and collapse whitespace for a safe plain-text rendering of a
 *  source description. The source text itself is never altered upstream; this
 *  only affects presentation. */
function stripHtml(html: string): string {
  return html
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<\/p>/gi, '\n\n')
    .replace(/<[^>]+>/g, '')
    .replace(/&nbsp;/g, ' ')
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/[ \t]+\n/g, '\n')
    .replace(/\n{3,}/g, '\n\n')
    .trim();
}
