/**
 * Minimal i18n for the mobile scaffold (EN / FR / AR), a subset of the desktop
 * dictionary at `client/src/i18n/dict.ts`. Strings are copied verbatim from the
 * desktop so the two stay consistent. The full dictionary (and Urdu) is part of
 * the later UI work; see README "Next steps".
 */
export type Lang = 'en' | 'fr' | 'ar';

export const LANGS: Array<{ id: Lang; name: string; native: string; dir: 'ltr' | 'rtl' }> = [
  { id: 'en', name: 'English', native: 'English', dir: 'ltr' },
  { id: 'fr', name: 'French', native: 'Francais', dir: 'ltr' },
  { id: 'ar', name: 'Arabic', native: 'العربية', dir: 'rtl' },
];

type Entry = Record<Lang, string>;

const DICT = {
  'app.title': { en: 'Miqaat', fr: 'Miqaat', ar: 'ميقات' },
  'app.subtitle': {
    en: 'Prayer times',
    fr: 'Horaires de priere',
    ar: 'مواقيت الصلاة',
  },
  'prayer.fajr': { en: 'Fajr', fr: 'Fajr', ar: 'الفجر' },
  'prayer.sunrise': { en: 'Sunrise', fr: 'Lever', ar: 'الشروق' },
  'prayer.dhuhr': { en: 'Dhuhr', fr: 'Dhouhr', ar: 'الظهر' },
  'prayer.asr': { en: 'Asr', fr: 'Asr', ar: 'العصر' },
  'prayer.maghrib': { en: 'Maghrib', fr: 'Maghrib', ar: 'المغرب' },
  'prayer.isha': { en: 'Isha', fr: 'Isha', ar: 'العشاء' },
  'ui.next': { en: 'Next', fr: 'Prochaine', ar: 'التالية' },
  'ui.passed': { en: 'Passed', fr: 'Passee', ar: 'مرت' },
  'ui.in': { en: 'in', fr: 'dans', ar: 'خلال' },
  'ui.now': { en: 'Now', fr: 'Maintenant', ar: 'الآن' },
  'verse.title': { en: 'Verse of the day', fr: 'Verset du jour', ar: 'آية اليوم' },
  'verse.loading': { en: 'Loading verse...', fr: 'Chargement...', ar: 'جار التحميل...' },
  'verse.error': {
    en: 'Could not load the verse. Check your connection.',
    fr: 'Impossible de charger le verset. Verifiez votre connexion.',
    ar: 'تعذر تحميل الآية. تحقق من اتصالك.',
  },
  'verse.source': { en: 'Source', fr: 'Source', ar: 'المصدر' },
} satisfies Record<string, Entry>;

export type DictKey = keyof typeof DICT;

export function t(key: DictKey, lang: Lang): string {
  return DICT[key][lang];
}

export function isRtl(lang: Lang): boolean {
  return LANGS.find((l) => l.id === lang)?.dir === 'rtl';
}
