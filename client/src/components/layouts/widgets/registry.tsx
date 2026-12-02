import type { ComponentType, ReactNode } from 'react';
import { Clock, Hourglass, Sun, LayoutGrid, Compass, Volume2, Radio, BookOpen } from 'lucide-react';
import { HijriCard } from '@/components/date/HijriCard';
import { NextPrayerBanner } from '@/components/prayer/NextPrayerBanner';
import { PrayerArcStrip } from '@/components/prayer/PrayerArcStrip';
import { PrayerGrid } from '@/components/prayer/PrayerGrid';
import { QiblaCard } from '@/components/qibla/QiblaCard';
import { AthanPlayer } from '@/components/athan/AthanPlayer';
import { RadioPlayer } from '@/components/athan/RadioPlayer';
import { HomeContentRow } from '@/components/content/HomeContentRow';
import type { LayoutProps } from '../types';

/**
 * Registry of widgets the customizable dashboard (LayoutCustom) can place.
 * Each widget renders an existing card from `LayoutProps`, and declares a
 * default grid box plus minimums (in react-grid-layout units, 12-col grid,
 * `rowHeight` px per row). The id is the stable key persisted in the saved
 * layout, so never rename one without a migration of `settings.custom_layout`.
 */
export interface WidgetDef {
  id: string;
  titleKey: string;
  icon: ComponentType<{ className?: string }>;
  default: { w: number; h: number; minW: number; minH: number };
  render: (p: LayoutProps) => ReactNode;
}

export const WIDGETS: WidgetDef[] = [
  {
    id: 'clock',
    titleKey: 'widget.clock',
    icon: Clock,
    default: { w: 4, h: 7, minW: 3, minH: 5 },
    render: (p) => <HijriCard tz={p.tz} />,
  },
  {
    id: 'next',
    titleKey: 'widget.next',
    icon: Hourglass,
    default: { w: 8, h: 7, minW: 4, minH: 5 },
    render: (p) =>
      p.prayerTimesQ.data ? (
        <NextPrayerBanner
          next={p.next}
          settings={p.settings}
          motifEnabled={p.motifEnabled}
          prayerTimes={p.prayerTimesQ.data}
        />
      ) : null,
  },
  {
    id: 'arc',
    titleKey: 'widget.arc',
    icon: Sun,
    default: { w: 8, h: 9, minW: 6, minH: 7 },
    render: (p) =>
      p.prayerTimesQ.data ? (
        <PrayerArcStrip
          times={p.prayerTimesQ.data}
          nextName={p.next.name}
          timeFormat={p.settings.time_format}
          tz={p.tz}
        />
      ) : null,
  },
  {
    id: 'grid',
    titleKey: 'widget.grid',
    icon: LayoutGrid,
    default: { w: 8, h: 6, minW: 4, minH: 4 },
    render: (p) =>
      p.prayerTimesQ.data ? (
        <PrayerGrid times={p.prayerTimesQ.data} next={p.next} settings={p.settings} />
      ) : null,
  },
  {
    id: 'qibla',
    titleKey: 'widget.qibla',
    icon: Compass,
    default: { w: 4, h: 15, minW: 3, minH: 10 },
    render: (p) => <QiblaCard lat={p.location?.lat} lng={p.location?.lng} className="h-full" />,
  },
  {
    id: 'athan',
    titleKey: 'widget.athan',
    icon: Volume2,
    default: { w: 4, h: 14, minW: 3, minH: 8 },
    render: (p) => <AthanPlayer settings={p.settings} />,
  },
  {
    id: 'radio',
    titleKey: 'widget.radio',
    icon: Radio,
    default: { w: 4, h: 14, minW: 3, minH: 8 },
    render: (p) => <RadioPlayer settings={p.settings} />,
  },
  {
    id: 'daily',
    titleKey: 'widget.daily',
    icon: BookOpen,
    default: { w: 12, h: 11, minW: 6, minH: 7 },
    render: () => <HomeContentRow />,
  },
];

export const WIDGET_BY_ID: Record<string, WidgetDef> = Object.fromEntries(
  WIDGETS.map((w) => [w.id, w]),
);
