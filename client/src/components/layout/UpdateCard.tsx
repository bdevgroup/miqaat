import { Download, RefreshCw, AlertCircle, ExternalLink } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { useUpdater } from '@/hooks/useUpdater';
import { useI18n } from '@/i18n/useI18n';

const RELEASES_URL = 'https://github.com/bdevgroup/miqaat/releases/latest';

/**
 * Compact, always-present update entry point for the sidebar. The top
 * UpdateBanner is dismissible, so this card keeps the update reachable after
 * it's closed. Renders nothing unless an update is available/in progress, and
 * only in Electron.
 */
export function UpdateCard() {
  const { supported, status, installUpdate } = useUpdater();
  const { t } = useI18n();

  if (!supported) return null;
  if (status.kind === 'idle' || status.kind === 'checking' || status.kind === 'not-available') {
    return null;
  }

  const version =
    status.kind === 'available' || status.kind === 'downloaded' ? status.version : undefined;
  const downloaded = status.kind === 'downloaded';
  const downloading = status.kind === 'downloading';
  const openReleases = () => window.electronAPI?.openExternal(RELEASES_URL);

  return (
    <Card className="flex flex-col gap-2 border-primary/30 bg-primary/5 p-3">
      <div className="flex items-center gap-2 text-xs font-semibold">
        {downloading ? (
          <RefreshCw className="h-3.5 w-3.5 animate-spin text-primary" />
        ) : downloaded ? (
          <AlertCircle className="h-3.5 w-3.5 text-primary" />
        ) : (
          <Download className="h-3.5 w-3.5 text-primary" />
        )}
        <span className="truncate">
          {downloaded
            ? t('update.ready')
            : downloading
              ? `${t('update.downloading')} — ${status.percent.toFixed(0)}%`
              : t('update.available')}
        </span>
      </div>

      {version && <span className="text-[11px] text-muted-foreground">v{version}</span>}

      {downloading && (
        <div className="h-1 w-full overflow-hidden rounded-full bg-secondary">
          <div className="h-full bg-primary transition-[width]" style={{ width: `${status.percent}%` }} />
        </div>
      )}

      {downloaded ? (
        <Button size="sm" className="w-full" onClick={() => installUpdate()}>
          {t('update.install')}
        </Button>
      ) : (
        <Button size="sm" variant="outline" className="w-full gap-1.5" onClick={openReleases}>
          <ExternalLink className="h-3.5 w-3.5" /> {t('update.download')}
        </Button>
      )}
    </Card>
  );
}
