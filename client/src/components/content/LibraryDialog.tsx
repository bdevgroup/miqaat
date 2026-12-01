import { useState } from 'react';
import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription,
} from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import {
  Library, Loader2, AlertCircle, ChevronRight, ArrowLeft,
  BookOpen, FileText, Headphones, Layers,
} from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import { useLibraryItems, useLibraryItem, type LibraryType } from '@/hooks/useContent';
import { LibraryItemView } from './LibraryItemView';
import { cn } from '@/lib/cn';

/** Browsable library tabs. "showall" leads; the rest mirror the IslamHouse v3
 *  type slugs. Videos/fatwa are intentionally omitted from the quick tabs to
 *  keep the opt-in surface focused on read-and-listen (books/articles/audio). */
const TABS: Array<{ type: LibraryType; labelKey: string; Icon: typeof BookOpen }> = [
  { type: 'showall', labelKey: 'library.tab.all', Icon: Layers },
  { type: 'books', labelKey: 'library.tab.books', Icon: BookOpen },
  { type: 'articles', labelKey: 'library.tab.articles', Icon: FileText },
  { type: 'audios', labelKey: 'library.tab.audios', Icon: Headphones },
];

/**
 * The opt-in "Read and listen" library (IslamHouse.com). Browse books,
 * articles, and audio in the current UI language by type, open a text item in a
 * reader or play an audio item in a simple player. Everything is fetched lazily
 * through the loopback content API and cached (offline-safe after first load);
 * every item shows its IslamHouse source line. RTL-correct. Does not touch the
 * prayer-times home screen — it opens only from the bottom-bar entry.
 */
export function LibraryDialog({
  open,
  onOpenChange,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const { t, lang } = useI18n();
  const uiRtl = lang === 'ar' || lang === 'ur';

  const [type, setType] = useState<LibraryType>('showall');
  const [itemId, setItemId] = useState<string | null>(null);

  const items = useLibraryItems(lang, type, open && itemId === null);
  const item = useLibraryItem(lang, itemId, open && itemId !== null);

  function handleOpenChange(next: boolean) {
    if (!next) {
      setType('showall');
      setItemId(null);
    }
    onOpenChange(next);
  }

  const inItem = itemId !== null;

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent className="flex max-h-[85vh] max-w-2xl flex-col gap-4 overflow-hidden">
        <DialogHeader className="shrink-0">
          <DialogTitle className="flex items-center gap-2 font-display text-2xl">
            <Library className="h-5 w-5 text-primary" />
            {t('library.title')}
          </DialogTitle>
          <DialogDescription>{t('library.subtitle')}</DialogDescription>
        </DialogHeader>

        {/* Back control when reading one item */}
        {inItem && (
          <button
            type="button"
            onClick={() => setItemId(null)}
            className="inline-flex shrink-0 items-center gap-1.5 self-start rounded-md border px-2 py-1 text-xs text-muted-foreground hover:bg-muted hover:text-foreground"
          >
            <ArrowLeft className={cn('h-3.5 w-3.5', uiRtl && 'rotate-180')} />
            {t('library.back')}
          </button>
        )}

        {/* Type tabs — hidden while reading an item */}
        {!inItem && (
          <div className="flex shrink-0 flex-wrap gap-1.5">
            {TABS.map(({ type: tt, labelKey, Icon }) => (
              <button
                key={tt}
                type="button"
                onClick={() => setType(tt)}
                className={cn(
                  'inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs',
                  type === tt
                    ? 'border-primary bg-primary/10 text-foreground'
                    : 'text-muted-foreground hover:bg-muted',
                )}
              >
                <Icon className="h-3.5 w-3.5" />
                {t(labelKey)}
              </button>
            ))}
          </div>
        )}

        <div className="min-h-0 flex-1 overflow-auto">
          {/* Item list */}
          {!inItem && (
            <ListState loading={items.isLoading} error={items.isError} onRetry={() => items.refetch()}>
              {items.data && items.data.length === 0 ? (
                <p className="p-4 text-sm text-muted-foreground">{t('library.empty')}</p>
              ) : (
                <ul className="divide-y rounded-md border bg-card/40">
                  {items.data?.map((it) => (
                    <li key={it.id}>
                      <button
                        type="button"
                        onClick={() => setItemId(it.id)}
                        className={cn(
                          'flex w-full items-start justify-between gap-2 p-3 text-start text-sm hover:bg-muted',
                          uiRtl && 'text-right',
                        )}
                        dir={uiRtl ? 'rtl' : 'ltr'}
                      >
                        <span className="flex min-w-0 flex-col gap-0.5">
                          <span className="truncate">{it.title}</span>
                          {(it.author || it.publisher) && (
                            <span className="truncate text-xs text-muted-foreground">
                              {[it.author, it.publisher].filter(Boolean).join(' · ')}
                            </span>
                          )}
                        </span>
                        <span className="flex shrink-0 items-center gap-1.5">
                          <TypeBadge type={it.type} />
                          <ChevronRight
                            className={cn('h-4 w-4 text-muted-foreground', uiRtl && 'rotate-180')}
                          />
                        </span>
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </ListState>
          )}

          {/* One item */}
          {inItem && (
            <ListState loading={item.isLoading} error={item.isError} onRetry={() => item.refetch()}>
              {item.data && (
                <div className="rounded-md border bg-card/40 p-4">
                  <LibraryItemView item={item.data} />
                </div>
              )}
            </ListState>
          )}
        </div>
      </DialogContent>
    </Dialog>
  );
}

function TypeBadge({ type }: { type: string }) {
  const { t } = useI18n();
  const known = ['books', 'articles', 'audios', 'videos', 'fatwa'].includes(type);
  if (!type) return null;
  return (
    <span className="rounded-full bg-muted px-2 py-0.5 text-[10px] text-muted-foreground">
      {known ? t(`library.type.${type}`) : type}
    </span>
  );
}

/** Shared loading/error/content wrapper. */
function ListState({
  loading,
  error,
  onRetry,
  children,
}: {
  loading: boolean;
  error: boolean;
  onRetry: () => void;
  children: React.ReactNode;
}) {
  const { t } = useI18n();
  if (loading) {
    return (
      <div className="flex items-center gap-2 p-4 text-sm text-muted-foreground">
        <Loader2 className="h-4 w-4 animate-spin" /> {t('content.loading')}
      </div>
    );
  }
  if (error) {
    return (
      <div className="flex flex-col items-start gap-2 p-4 text-sm">
        <div className="flex items-center gap-2 text-destructive">
          <AlertCircle className="h-4 w-4" /> {t('content.error')}
        </div>
        <Button size="sm" variant="outline" onClick={onRetry}>
          {t('content.retry')}
        </Button>
      </div>
    );
  }
  return <>{children}</>;
}
