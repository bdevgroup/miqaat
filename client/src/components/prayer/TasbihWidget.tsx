import { useEffect, useState } from 'react';
import { ChevronDown, RotateCcw } from 'lucide-react';
import { useTick } from '@/contexts/TickContext';
import { useI18n } from '@/i18n/useI18n';
import { cn } from '@/lib/cn';
import {
  TASBIH_TOTAL, tasbihProgress, readTasbih, writeTasbih,
} from '@/lib/tasbih';

/**
 * Tap-to-count Fatima's tasbih (33 / 33 / 34 = 100) for the gap between
 * prayers. Lives at the foot of the next-prayer banner, collapsed by default
 * so it stays subordinate to the countdown. The running tally persists
 * per-day in localStorage and resets at local midnight, mirroring the Friday
 * Salawat counter.
 *
 * `ambient` flips the palette to `currentColor` tints so it reads on the
 * banner's time-aware gradient; otherwise it uses the theme's primary.
 */
export function TasbihWidget({ tz, ambient }: { tz?: string; ambient: boolean }) {
  const now = useTick();
  const { t } = useI18n();
  const [open, setOpen] = useState(false);
  const [count, setCount] = useState(() => readTasbih(now, tz));

  // Re-read on each minute boundary so the daily reset lands without a
  // dedicated midnight scheduler (same approach as the Salawat counter).
  useEffect(() => {
    setCount(readTasbih(now, tz));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [Math.floor(now.getTime() / 60000), tz]);

  const prog = tasbihProgress(count);

  const tap = () => {
    if (prog.complete) return;
    const next = count + 1;
    setCount(next);
    writeTasbih(now, next, tz);
  };

  const reset = () => {
    setCount(0);
    writeTasbih(now, 0, tz);
  };

  const target = prog.complete ? TASBIH_TOTAL : prog.phase.target;
  const done = prog.complete ? TASBIH_TOTAL : prog.inPhase;

  return (
    <div className={cn('mt-1 border-t pt-3', ambient ? 'border-current/15' : 'border-border/60')}>
      <div className="flex items-center justify-between gap-2">
        <button
          type="button"
          onClick={() => setOpen((v) => !v)}
          aria-expanded={open}
          className={cn(
            'flex items-center gap-1.5 text-[11px] uppercase tracking-[0.18em] transition-opacity',
            ambient
              ? 'opacity-75 hover:opacity-100'
              : 'text-muted-foreground hover:text-foreground',
          )}
        >
          <ChevronDown className={cn('h-3.5 w-3.5 transition-transform', open && 'rotate-180')} />
          {t('tasbih.title')}
        </button>
        <span
          className={cn(
            'font-mono text-xs tabular-nums',
            ambient ? 'opacity-70' : 'text-muted-foreground',
          )}
        >
          {prog.count}/{TASBIH_TOTAL}
        </span>
      </div>

      {open && (
        <div className="mt-3 flex items-center gap-2">
          <button
            type="button"
            onClick={tap}
            disabled={prog.complete}
            aria-label={t('tasbih.tap')}
            className={cn(
              'flex flex-1 items-center justify-between gap-3 rounded-md px-4 py-2.5 text-left transition-all active:scale-[0.99] disabled:active:scale-100',
              ambient ? 'bg-current/10 hover:bg-current/15' : 'bg-primary/10 hover:bg-primary/15',
              prog.complete && 'opacity-70',
            )}
          >
            <span className="flex flex-col gap-0.5">
              <span className="text-lg leading-none">{prog.phase.arabic}</span>
              <span
                className={cn(
                  'text-[11px] uppercase tracking-wider',
                  ambient ? 'opacity-70' : 'text-muted-foreground',
                )}
              >
                {prog.complete ? t('tasbih.complete') : t(`tasbih.${prog.phase.key}`)}
              </span>
            </span>
            <span className="font-mono text-2xl font-medium tabular-nums">
              {done}
              <span className={cn('text-sm', ambient ? 'opacity-60' : 'text-muted-foreground')}>
                /{target}
              </span>
            </span>
          </button>
          <button
            type="button"
            onClick={reset}
            disabled={prog.count === 0}
            title={t('tasbih.reset')}
            aria-label={t('tasbih.reset')}
            className={cn(
              'shrink-0 rounded-md p-2 transition-colors disabled:opacity-40',
              ambient ? 'hover:bg-current/10' : 'hover:bg-muted',
            )}
          >
            <RotateCcw className="h-4 w-4" />
          </button>
        </div>
      )}
    </div>
  );
}
