import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Download, RefreshCw, AlertCircle, ExternalLink, X } from 'lucide-react';
import { useUpdater } from '@/hooks/useUpdater';
import { useI18n } from '@/i18n/useI18n';
import { cn } from '@/lib/cn';

const RELEASES_URL = 'https://github.com/bdevgroup/miqaat/releases/latest';
const DISMISS_KEY = 'miqaat:update-banner-dismissed';

/**
 * Thin banner above the TopBar when an update is available/downloaded.
 * Dismissible: once closed it stays hidden for that version, and the update
 * remains reachable from the sidebar's UpdateCard. Only mounts in Electron.
 *
 * Every state offers a "Download from GitHub" escape hatch because the
 * electron-updater auto-install path needs the running .app to be signed by
 * the same Developer ID; until then the fallback links to the release page.
 */
export function UpdateBanner() {
  const { supported, status, installUpdate } = useUpdater();
  const { t } = useI18n();
  const [dismissed, setDismissed] = useState<string | null>(() => {
    try { return localStorage.getItem(DISMISS_KEY); } catch { return null; }
  });

  if (!supported) return null;
  if (status.kind === 'idle' || status.kind === 'checking' || status.kind === 'not-available') {
    return null;
  }

  const version =
    status.kind === 'available' || status.kind === 'downloaded' ? status.version : undefined;
  // Dismiss is keyed by version (or kind for versionless states) so a *newer*
  // update resurfaces the banner even after an earlier one was dismissed.
  const sig = version ?? status.kind;
  if (dismissed === sig) return null;

  const dismiss = () => {
    setDismissed(sig);
    try { localStorage.setItem(DISMISS_KEY, sig); } catch { /* private mode */ }
  };
  const openReleases = () => window.electronAPI?.openExternal(RELEASES_URL);

  const downloaded = status.kind === 'downloaded';
  const downloading = status.kind === 'downloading';

  return (
    <div
      className={cn(
        'flex items-center justify-between gap-3 border-b px-6 py-1.5 text-sm',
        downloaded ? 'bg-primary/10 text-foreground' : 'bg-accent/40 text-accent-foreground',
      )}
    >
      <div className="flex min-w-0 items-center gap-2">
        {downloading ? (
          <RefreshCw className="h-3.5 w-3.5 shrink-0 animate-spin" />
        ) : downloaded ? (
          <AlertCircle className="h-3.5 w-3.5 shrink-0 text-primary" />
        ) : (
          <Download className="h-3.5 w-3.5 shrink-0" />
        )}
        <span className="truncate">
          {downloading
            ? `${t('update.downloading')} — ${status.percent.toFixed(0)}%`
            : downloaded
              ? `${t('update.ready')} (v${status.version})`
              : `${t('update.available')}${version ? ` (v${version})` : ''}`}
        </span>
      </div>

      <div className="flex shrink-0 items-center gap-2">
        {downloading && (
          <div className="hidden h-1 w-24 overflow-hidden rounded-full bg-secondary md:block md:w-40">
            <div className="h-full bg-primary transition-[width]" style={{ width: `${status.percent}%` }} />
          </div>
        )}
        {downloaded ? (
          <>
            <Button size="sm" variant="ghost" onClick={openReleases}>
              <ExternalLink className="h-3.5 w-3.5" /> {t('update.download')}
            </Button>
            <Button size="sm" onClick={() => installUpdate()}>{t('update.install')}</Button>
          </>
        ) : (
          <Button size="sm" variant="outline" onClick={openReleases}>
            <ExternalLink className="h-3.5 w-3.5" /> {t('update.download')}
          </Button>
        )}
        <button
          type="button"
          onClick={dismiss}
          aria-label={t('update.dismiss')}
          title={t('update.dismiss')}
          className="rounded p-1 opacity-70 transition-opacity hover:opacity-100"
        >
          <X className="h-3.5 w-3.5" />
        </button>
      </div>
    </div>
  );
}
