import { useState } from 'react';
import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription,
} from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import { Library, Loader2, AlertCircle, ChevronRight, ArrowLeft } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import {
  useHadithCategories,
  useHadithList,
  useHadith,
} from '@/hooks/useContent';
import { HadithView } from './HadithView';
import { cn } from '@/lib/cn';

/**
 * Small browsable HadeethEnc collection: pick a topic, see its hadiths, open
 * one. Three in-place views driven by local state; everything is fetched lazily
 * and cached (offline-safe after first load). RTL-correct lists.
 */
export function HadithCollectionDialog({
  open,
  onOpenChange,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const { t, lang } = useI18n();
  const uiRtl = lang === 'ar' || lang === 'ur';

  const [categoryId, setCategoryId] = useState<string | null>(null);
  const [categoryTitle, setCategoryTitle] = useState<string>('');
  const [hadithId, setHadithId] = useState<number | null>(null);

  const cats = useHadithCategories(lang, open && categoryId === null);
  const list = useHadithList(lang, categoryId, open && categoryId !== null && hadithId === null);
  const hadith = useHadith(lang, hadithId, open && hadithId !== null);

  // Reset the drill-down whenever the dialog is closed.
  function handleOpenChange(next: boolean) {
    if (!next) {
      setCategoryId(null);
      setCategoryTitle('');
      setHadithId(null);
    }
    onOpenChange(next);
  }

  const inList = categoryId !== null && hadithId === null;
  const inHadith = hadithId !== null;

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent className="flex max-h-[85vh] max-w-2xl flex-col gap-4 overflow-hidden">
        <DialogHeader className="shrink-0">
          <DialogTitle className="flex items-center gap-2 font-display text-2xl">
            <Library className="h-5 w-5 text-primary" />
            {t('hadith.browse.title')}
          </DialogTitle>
          <DialogDescription>{t('hadith.browse.subtitle')}</DialogDescription>
        </DialogHeader>

        {/* Back control for the two deeper views */}
        {(inList || inHadith) && (
          <button
            type="button"
            onClick={() => (inHadith ? setHadithId(null) : (setCategoryId(null), setCategoryTitle('')))}
            className="inline-flex shrink-0 items-center gap-1.5 self-start rounded-md border px-2 py-1 text-xs text-muted-foreground hover:bg-muted hover:text-foreground"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            {t('hadith.browse.back')}
            {inList && categoryTitle ? ` · ${categoryTitle}` : ''}
          </button>
        )}

        <div className="min-h-0 flex-1 overflow-auto">
          {/* View 1: categories */}
          {categoryId === null && (
            <ListState
              loading={cats.isLoading}
              error={cats.isError}
              onRetry={() => cats.refetch()}
            >
              <ul className="divide-y rounded-md border bg-card/40">
                {cats.data?.map((c) => (
                  <li key={c.id}>
                    <button
                      type="button"
                      onClick={() => {
                        setCategoryId(c.id);
                        setCategoryTitle(c.title);
                      }}
                      className={cn(
                        'flex w-full items-center justify-between gap-2 p-3 text-start text-sm hover:bg-muted',
                        uiRtl && 'text-right',
                      )}
                      dir={uiRtl ? 'rtl' : 'ltr'}
                    >
                      <span>{c.title}</span>
                      <ChevronRight className={cn('h-4 w-4 shrink-0 text-muted-foreground', uiRtl && 'rotate-180')} />
                    </button>
                  </li>
                ))}
              </ul>
            </ListState>
          )}

          {/* View 2: hadiths in a category */}
          {inList && (
            <ListState
              loading={list.isLoading}
              error={list.isError}
              onRetry={() => list.refetch()}
            >
              {list.data && list.data.length === 0 ? (
                <p className="p-4 text-sm text-muted-foreground">{t('hadith.browse.empty')}</p>
              ) : (
                <ul className="divide-y rounded-md border bg-card/40">
                  {list.data?.map((h) => (
                    <li key={h.id}>
                      <button
                        type="button"
                        onClick={() => setHadithId(h.id)}
                        className={cn(
                          'flex w-full items-center justify-between gap-2 p-3 text-start text-sm hover:bg-muted',
                          uiRtl && 'text-right',
                        )}
                        dir={uiRtl ? 'rtl' : 'ltr'}
                      >
                        <span>{h.title}</span>
                        <ChevronRight className={cn('h-4 w-4 shrink-0 text-muted-foreground', uiRtl && 'rotate-180')} />
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </ListState>
          )}

          {/* View 3: one hadith */}
          {inHadith && (
            <ListState
              loading={hadith.isLoading}
              error={hadith.isError}
              onRetry={() => hadith.refetch()}
            >
              {hadith.data && (
                <div className="rounded-md border bg-card/40 p-4">
                  <HadithView hadith={hadith.data} />
                </div>
              )}
            </ListState>
          )}
        </div>
      </DialogContent>
    </Dialog>
  );
}

/** Shared loading/error/content wrapper for the three views. */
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
