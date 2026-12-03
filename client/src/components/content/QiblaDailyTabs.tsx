import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import { Compass, BookOpen } from 'lucide-react';
import { QiblaCard } from '@/components/qibla/QiblaCard';
import { HomeContentRow } from './HomeContentRow';
import { useI18n } from '@/i18n/useI18n';

/**
 * Qibla and the daily reads (Surah/Hadith of the day) as sibling tabs instead
 * of two cards stacked in the center column. Only one renders at a time, so
 * they can never overlap or fight for vertical space — a structural fix for
 * the recurring compass/reads overlap, independent of flex sizing.
 */
export function QiblaDailyTabs({ lat, lng }: { lat?: number; lng?: number }) {
  const { t } = useI18n();
  return (
    <Tabs defaultValue="qibla" className="flex min-h-0 flex-1 flex-col gap-3">
      <TabsList className="self-start">
        <TabsTrigger value="qibla" data-tour="qibla">
          <Compass className="mr-1 h-3.5 w-3.5" /> {t('qibla.title')}
        </TabsTrigger>
        <TabsTrigger value="reads">
          <BookOpen className="mr-1 h-3.5 w-3.5" /> {t('reads.tab')}
        </TabsTrigger>
      </TabsList>

      <TabsContent value="qibla" className="min-h-0 flex-1">
        <QiblaCard lat={lat} lng={lng} hideHeader className="h-full" />
      </TabsContent>

      <TabsContent value="reads" className="min-h-0 flex-1">
        <HomeContentRow />
      </TabsContent>
    </Tabs>
  );
}
