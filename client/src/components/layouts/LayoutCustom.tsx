import { useState } from 'react';
import GridLayout, { WidthProvider, type Layout } from 'react-grid-layout';
import 'react-grid-layout/css/styles.css';
import 'react-resizable/css/styles.css';
import { Button } from '@/components/ui/button';
import { Sheet, SheetTrigger, SheetContent, SheetTitle } from '@/components/ui/sheet';
import { Pencil, Check, Plus, X, GripVertical, MapPin } from 'lucide-react';
import { Card } from '@/components/ui/card';
import { WIDGETS, WIDGET_BY_ID } from './widgets/registry';
import { useUpdateSettings } from '@/hooks/useSettings';
import { useI18n } from '@/i18n/useI18n';
import { cn } from '@/lib/cn';
import type { LayoutProps } from './types';

const Grid = WidthProvider(GridLayout);
const COLS = 12;
const ROW_HEIGHT = 28;

type Item = { i: string; x: number; y: number; w: number; h: number };

/** Sensible starter arrangement for a first visit (before the user edits). */
const DEFAULT_ITEMS: Item[] = [
  { i: 'clock', x: 0, y: 0, w: 4, h: 7 },
  { i: 'next', x: 4, y: 0, w: 8, h: 7 },
  { i: 'arc', x: 0, y: 7, w: 8, h: 9 },
  { i: 'qibla', x: 8, y: 7, w: 4, h: 16 },
  { i: 'athan', x: 0, y: 16, w: 4, h: 14 },
  { i: 'radio', x: 4, y: 16, w: 4, h: 14 },
  { i: 'daily', x: 0, y: 30, w: 12, h: 11 },
];

function parseItems(raw: string | undefined): Item[] {
  if (!raw) return DEFAULT_ITEMS;
  try {
    const parsed = JSON.parse(raw) as { items?: Item[] };
    const items = (parsed.items ?? []).filter((it) => WIDGET_BY_ID[it.i]);
    if (items.length) return items;
  } catch {
    /* fall through to defaults */
  }
  return DEFAULT_ITEMS;
}

/**
 * Layout G · Custom — a user-arrangeable widget grid. Non-destructive: it
 * sits alongside the curated preset layouts rather than replacing them. The
 * arrangement (positions + sizes + which widgets are shown) persists in
 * `settings.custom_layout` as JSON, so it survives restarts and matches how
 * every other preference is stored. Drag + resize are gated behind an edit
 * mode so normal use can't nudge the board by accident.
 */
export function LayoutCustom(props: LayoutProps) {
  const { settings, location } = props;
  const { t, dir } = useI18n();
  const update = useUpdateSettings();
  const [editing, setEditing] = useState(false);
  const [items, setItems] = useState<Item[]>(() => parseItems(settings.custom_layout));

  const visibleIds = new Set(items.map((it) => it.i));
  const available = WIDGETS.filter((w) => !visibleIds.has(w.id));

  const persist = (next: Item[]) => {
    setItems(next);
    update.mutate({ custom_layout: JSON.stringify({ items: next }) });
  };

  const layout: Layout[] = items.map((it) => ({
    ...it,
    minW: WIDGET_BY_ID[it.i]?.default.minW ?? 2,
    minH: WIDGET_BY_ID[it.i]?.default.minH ?? 2,
  }));

  const onStop = (next: Layout[]) =>
    persist(next.map((l) => ({ i: l.i, x: l.x, y: l.y, w: l.w, h: l.h })));

  const addWidget = (id: string) => {
    const def = WIDGET_BY_ID[id];
    if (!def) return;
    const maxY = items.reduce((m, it) => Math.max(m, it.y + it.h), 0);
    persist([...items, { i: id, x: 0, y: maxY, w: def.default.w, h: def.default.h }]);
  };

  const removeWidget = (id: string) => persist(items.filter((it) => it.i !== id));

  return (
    <main className="flex-1 overflow-auto p-4">
      <div className="mx-auto max-w-6xl">
        <div className="mb-3 flex items-center justify-between gap-2">
          <span className="text-xs uppercase tracking-[0.18em] text-muted-foreground">
            {t('layout.custom.name')}
          </span>
          <div className="flex items-center gap-2">
            {editing && (
              <Sheet>
                <SheetTrigger asChild>
                  <Button variant="outline" size="sm" className="gap-2">
                    <Plus className="h-4 w-4" /> {t('widget.add')}
                  </Button>
                </SheetTrigger>
                <SheetContent>
                  <SheetTitle className="text-xs uppercase tracking-[0.18em] text-muted-foreground">
                    {t('widget.library')}
                  </SheetTitle>
                  <div className="mx-auto mt-4 grid w-full max-w-2xl grid-cols-2 gap-2 sm:grid-cols-3">
                    {available.length === 0 && (
                      <div className="col-span-full py-4 text-center text-sm text-muted-foreground">
                        {t('widget.none')}
                      </div>
                    )}
                    {available.map((w) => (
                      <Button
                        key={w.id}
                        variant="ghost"
                        className="w-full justify-start gap-2"
                        onClick={() => addWidget(w.id)}
                      >
                        <w.icon className="h-4 w-4" /> {t(w.titleKey)}
                      </Button>
                    ))}
                  </div>
                </SheetContent>
              </Sheet>
            )}
            <Button
              variant={editing ? 'default' : 'outline'}
              size="sm"
              className="gap-2"
              onClick={() => setEditing((e) => !e)}
            >
              {editing ? (
                <><Check className="h-4 w-4" /> {t('widget.done')}</>
              ) : (
                <><Pencil className="h-4 w-4" /> {t('widget.edit')}</>
              )}
            </Button>
          </div>
        </div>

        {!location && (
          <Card className="mb-4 flex items-center gap-3 p-5 text-sm text-muted-foreground">
            <MapPin className="h-4 w-4" />
            {t('loc.choose')}
          </Card>
        )}

        {/* react-grid-layout positions items with left-based transforms and
            has no RTL mode, so it mis-places widgets under dir=rtl. Pin the
            grid geometry to LTR and restore the real direction per widget. */}
        <div dir="ltr">
        <Grid
          className={cn(editing && 'select-none')}
          layout={layout}
          cols={COLS}
          rowHeight={ROW_HEIGHT}
          margin={[16, 16]}
          isDraggable={editing}
          isResizable={editing}
          draggableHandle=".widget-drag"
          onDragStop={onStop}
          onResizeStop={onStop}
          compactType="vertical"
        >
          {items.map((it) => {
            const def = WIDGET_BY_ID[it.i];
            if (!def) return <div key={it.i} />;
            return (
              <div key={it.i} className="group">
                <div
                  dir={dir}
                  className={cn(
                    'relative flex h-full flex-col overflow-hidden',
                    editing && 'rounded-xl ring-1 ring-primary/40',
                  )}
                >
                  {editing && (
                    <div className="flex items-center justify-between gap-2 rounded-t-xl border-b border-primary/20 bg-card/80 px-2 py-1 backdrop-blur">
                      <span className="widget-drag flex flex-1 cursor-grab items-center gap-1 text-xs text-muted-foreground active:cursor-grabbing">
                        <GripVertical className="h-3.5 w-3.5" /> {t(def.titleKey)}
                      </span>
                      <button
                        type="button"
                        aria-label={t('widget.remove')}
                        onClick={() => removeWidget(it.i)}
                        className="rounded p-0.5 text-muted-foreground hover:bg-muted hover:text-foreground"
                      >
                        <X className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  )}
                  <div className="min-h-0 flex-1 overflow-auto scrollbar-hidden">
                    {def.render(props)}
                  </div>
                </div>
              </div>
            );
          })}
        </Grid>
        </div>
      </div>
    </main>
  );
}
