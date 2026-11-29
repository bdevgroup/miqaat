import { ExternalLink, BookOpen, ScrollText, Library } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import type { Lang } from '@/i18n/dict';

/**
 * "Sources & credits" settings panel. Treats attribution as a visible product
 * feature (IslamHouse's credit-only terms): lists the three content platforms
 * with links, and names the active Quran translation and tafsir for the
 * current UI language together with their version. Mirrors the README
 * Acknowledgments. The translation/tafsir metadata mirrors the bundled
 * @miqaat/content tables (the renderer never imports the package), so it stays
 * correct offline.
 */

interface SourceMeta {
  name: string;
  version: string;
  by?: string;
}

// Active Quran translation per app language — mirrors
// @miqaat/content DEFAULT_TRANSLATION_KEYS + TRANSLATION_META.
const ACTIVE_TRANSLATION: Record<Lang, SourceMeta> = {
  en: { name: 'English - Saheeh International', version: '1.1.2', by: 'Saheeh International' },
  fr: { name: 'French - Rachid Maach', version: '1.0.3', by: 'Rachid Maach' },
  ar: { name: 'Tafsir al-Muyassar (Arabic)', version: '1', by: 'King Fahd Complex' },
  ur: { name: 'Urdu - Muhammad Junagarhi', version: '1.1.3', by: 'Muhammad Junagarhi' },
};

// Active tafsir per app language — mirrors DEFAULT_TAFSIR_KEYS + TAFSIR_META.
// en/fr fall back to Arabic As-Saadi (QuranEnc has no en/fr tafsir).
const ACTIVE_TAFSIR: Record<Lang, SourceMeta> = {
  en: { name: 'Tafsir al-Saadi (Arabic)', version: '1.0.0', by: 'Abd al-Rahman al-Saadi' },
  fr: { name: 'Tafsir al-Saadi (Arabic)', version: '1.0.0', by: 'Abd al-Rahman al-Saadi' },
  ar: { name: 'Tafsir al-Saadi (Arabic)', version: '1.0.0', by: 'Abd al-Rahman al-Saadi' },
  ur: { name: 'Tafsir al-Saadi (Urdu)', version: '1.0.0', by: 'Abd al-Rahman al-Saadi' },
};

const PLATFORMS: Array<{
  host: string;
  url: string;
  descKey: string;
  Icon: typeof BookOpen;
}> = [
  { host: 'QuranEnc.com', url: 'https://quranenc.com', descKey: 'sources.quran.desc', Icon: BookOpen },
  { host: 'HadeethEnc.com', url: 'https://hadeethenc.com', descKey: 'sources.hadith.desc', Icon: ScrollText },
  { host: 'IslamHouse.com', url: 'https://islamhouse.com', descKey: 'sources.library.desc', Icon: Library },
];

export function SourcesCreditsPanel() {
  const { t, lang } = useI18n();
  const translation = ACTIVE_TRANSLATION[lang];
  const tafsir = ACTIVE_TAFSIR[lang];

  return (
    <div className="flex flex-col gap-4">
      <p className="text-xs leading-relaxed text-muted-foreground">{t('sources.hint')}</p>

      <ul className="flex flex-col gap-2">
        {PLATFORMS.map(({ host, url, descKey, Icon }) => (
          <li
            key={host}
            className="flex items-center justify-between gap-3 rounded-md border bg-card/40 p-3"
          >
            <div className="flex items-center gap-3">
              <Icon className="h-4 w-4 shrink-0 text-primary" />
              <div className="flex flex-col">
                <span className="text-sm font-medium">{host}</span>
                <span className="text-xs text-muted-foreground">{t(descKey)}</span>
              </div>
            </div>
            <a
              href={url}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 text-xs text-muted-foreground underline underline-offset-2 hover:text-foreground"
            >
              {t('sources.visit')}
              <ExternalLink className="h-3 w-3" />
            </a>
          </li>
        ))}
      </ul>

      <div className="flex flex-col gap-2 rounded-md border bg-card/40 p-3">
        <ActiveLine label={t('sources.active_translation')} meta={translation} versionLabel={t('sources.version')} />
        <ActiveLine label={t('sources.active_tafsir')} meta={tafsir} versionLabel={t('sources.version')} />
      </div>
    </div>
  );
}

function ActiveLine({
  label,
  meta,
  versionLabel,
}: {
  label: string;
  meta: SourceMeta;
  versionLabel: string;
}) {
  return (
    <div className="flex flex-col">
      <span className="text-[10px] uppercase tracking-[0.14em] text-muted-foreground">{label}</span>
      <span className="text-sm">{meta.name}</span>
      <span className="text-xs text-muted-foreground">
        {meta.by ? `${meta.by} · ` : ''}
        {versionLabel} {meta.version}
      </span>
    </div>
  );
}
