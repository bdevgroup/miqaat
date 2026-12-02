import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Sheet, SheetTrigger, SheetContent, SheetTitle } from '@/components/ui/sheet';
import { DateConverter } from '@/components/date/DateConverter';
import { MonthlyCalendarDialog } from '@/components/calendar/MonthlyCalendarDialog';
import { SupportDialog } from '@/components/support/SupportDialog';
import { HelpDialog } from '@/components/help/HelpDialog';
import { LibraryDialog } from '@/components/content/LibraryDialog';
import { AdhkarDialog } from '@/components/content/AdhkarDialog';
import { LayoutSwitcher } from './LayoutSwitcher';
import { LanguageSelector } from './LanguageSelector';
import { BookOpen, Library, Sunrise, Menu } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import type { AppSettings } from '@/types';

/**
 * Slim footer: a single "Menu" button opens a bottom drawer holding every
 * navigation item, which keeps the main view free of a crowded nav strip.
 * Quick appearance controls (layout + language) stay inline on the right.
 *
 * Library / Adhkar are controlled dialogs rendered OUTSIDE the drawer, so the
 * drawer can close before they open. The self-contained dialogs (Converter,
 * Monthly, Support, Help) live inside the drawer and layer over it — closing
 * the drawer would unmount them, so they intentionally leave it open behind.
 */
export function BottomBar({ settings }: { settings: AppSettings }) {
  const { t } = useI18n();
  const [menuOpen, setMenuOpen] = useState(false);
  const [libraryOpen, setLibraryOpen] = useState(false);
  const [adhkarOpen, setAdhkarOpen] = useState(false);
  const closeMenu = () => setMenuOpen(false);

  return (
    <footer className="flex items-center justify-between gap-4 border-t bg-card/40 px-6 py-2">
      <Sheet open={menuOpen} onOpenChange={setMenuOpen}>
        <SheetTrigger asChild>
          <Button variant="ghost" size="sm" className="gap-2" data-tour="nav-menu">
            <Menu className="h-4 w-4" /> {t('nav.menu')}
          </Button>
        </SheetTrigger>
        <SheetContent>
          <SheetTitle className="text-xs uppercase tracking-[0.18em] text-muted-foreground">
            {t('nav.title')}
          </SheetTitle>
          <div className="mx-auto mt-4 grid w-full max-w-2xl grid-cols-2 gap-2 sm:grid-cols-3">
            <Button variant="ghost" className="w-full justify-start gap-2" asChild>
              <a
                href="https://quran.com"
                target="_blank"
                rel="noopener noreferrer"
                onClick={closeMenu}
              >
                <BookOpen className="h-4 w-4" /> {t('ui.quran')}
              </a>
            </Button>
            <Button
              variant="ghost"
              className="w-full justify-start gap-2"
              onClick={() => { closeMenu(); setLibraryOpen(true); }}
            >
              <Library className="h-4 w-4" /> {t('library.nav')}
            </Button>
            <Button
              variant="ghost"
              className="w-full justify-start gap-2"
              onClick={() => { closeMenu(); setAdhkarOpen(true); }}
            >
              <Sunrise className="h-4 w-4" /> {t('adhkar.nav')}
            </Button>
            <DateConverter />
            <span data-tour="monthly"><MonthlyCalendarDialog /></span>
            <SupportDialog />
            <HelpDialog />
          </div>
        </SheetContent>
      </Sheet>

      {/* Controlled dialogs — mounted outside the drawer so closing it first
          doesn't unmount them. */}
      <LibraryDialog open={libraryOpen} onOpenChange={setLibraryOpen} />
      <AdhkarDialog open={adhkarOpen} onOpenChange={setAdhkarOpen} />

      <div className="flex items-center gap-3">
        <LayoutSwitcher settings={settings} />
        <LanguageSelector />
      </div>
    </footer>
  );
}
