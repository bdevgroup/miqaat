import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Sheet, SheetTrigger, SheetContent, SheetClose, SheetTitle } from '@/components/ui/sheet';
import { DateConverter } from '@/components/date/DateConverter';
import { MonthlyCalendarDialog } from '@/components/calendar/MonthlyCalendarDialog';
import { SupportDialog } from '@/components/support/SupportDialog';
import { HelpDialog } from '@/components/help/HelpDialog';
import { LibraryDialog } from '@/components/content/LibraryDialog';
import { AdhkarDialog } from '@/components/content/AdhkarDialog';
import { LayoutSwitcher } from './LayoutSwitcher';
import { LanguageSelector } from './LanguageSelector';
import { AnimatedMenuIcon } from './AnimatedMenuIcon';
import { LogoMark } from '@/components/brand/LogoMark';
import { BookOpen, Library, Sunrise, X } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import type { AppSettings } from '@/types';

/**
 * Primary navigation as a left (inline-start) slide-in drawer, opened by an
 * animated hamburger that lives at the very start of the TopBar. Replaces the
 * old crowded bottom nav bar. The drawer carries the full navigation plus the
 * appearance controls (layout + language). On RTL it slides from the right,
 * the inline-start side there.
 */
export function NavDrawer({ settings }: { settings: AppSettings }) {
  const { t, dir } = useI18n();
  const [open, setOpen] = useState(false);
  const [libraryOpen, setLibraryOpen] = useState(false);
  const [adhkarOpen, setAdhkarOpen] = useState(false);
  const close = () => setOpen(false);

  return (
    <>
      <Sheet open={open} onOpenChange={setOpen}>
        <SheetTrigger asChild>
          <Button
            variant="ghost"
            size="icon"
            className="shrink-0"
            aria-label={t('nav.menu')}
            data-tour="nav-menu"
          >
            <AnimatedMenuIcon open={open} />
          </Button>
        </SheetTrigger>

        <SheetContent side={dir === 'rtl' ? 'right' : 'left'} className="gap-0 p-0">
          <div className="flex items-center justify-between border-b px-4 py-3">
            <div className="flex items-center gap-2">
              <LogoMark variant="chrome" size={24} />
              <SheetTitle className="text-sm font-semibold tracking-wide">Miqāt</SheetTitle>
            </div>
            <SheetClose asChild>
              <Button variant="ghost" size="icon" className="h-7 w-7" aria-label={t('widget.remove')}>
                <X className="h-4 w-4" />
              </Button>
            </SheetClose>
          </div>

          <nav className="flex-1 overflow-y-auto p-3">
            <p className="px-2 pb-1 text-[11px] uppercase tracking-[0.18em] text-muted-foreground">
              {t('nav.title')}
            </p>
            {/* The dialog components render their own trigger buttons; this
                arbitrary variant forces every nav control into a uniform
                full-width list row regardless of its own styling. */}
            <div className="flex flex-col gap-0.5 [&_a]:w-full [&_a]:justify-start [&_button]:w-full [&_button]:justify-start">
              <Button variant="ghost" asChild>
                <a href="https://quran.com" target="_blank" rel="noopener noreferrer" onClick={close}>
                  <BookOpen className="h-4 w-4" /> {t('ui.quran')}
                </a>
              </Button>
              <Button variant="ghost" onClick={() => { close(); setLibraryOpen(true); }}>
                <Library className="h-4 w-4" /> {t('library.nav')}
              </Button>
              <Button variant="ghost" onClick={() => { close(); setAdhkarOpen(true); }}>
                <Sunrise className="h-4 w-4" /> {t('adhkar.nav')}
              </Button>
              <DateConverter />
              <span data-tour="monthly"><MonthlyCalendarDialog /></span>
              <SupportDialog />
              <HelpDialog />
            </div>

            <div className="my-3 border-t" />

            <p className="px-2 pb-2 text-[11px] uppercase tracking-[0.18em] text-muted-foreground">
              {t('nav.appearance')}
            </p>
            <div className="flex flex-col gap-2 px-1">
              <LayoutSwitcher settings={settings} />
              <LanguageSelector />
            </div>
          </nav>
        </SheetContent>
      </Sheet>

      {/* Controlled dialogs — outside the drawer so closing it first doesn't
          unmount them. */}
      <LibraryDialog open={libraryOpen} onOpenChange={setLibraryOpen} />
      <AdhkarDialog open={adhkarOpen} onOpenChange={setAdhkarOpen} />
    </>
  );
}
