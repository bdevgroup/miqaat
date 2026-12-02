import * as React from 'react';
import * as DialogPrimitive from '@radix-ui/react-dialog';
import { cn } from '@/lib/cn';

/**
 * Slide-in drawer built on Radix Dialog, with a `side` (left/right/top/
 * bottom). Animation lives in styles/globals.css (`.miqaat-sheet-*`) as real
 * CSS @keyframes — this project ships plain Tailwind v4 with no animate
 * plugin, and Radix only delays unmount until a CSS *animation* ends, so the
 * exit keyframe is what makes the close actually slide out.
 */
export const Sheet = DialogPrimitive.Root;
export const SheetTrigger = DialogPrimitive.Trigger;
export const SheetClose = DialogPrimitive.Close;

export type SheetSide = 'left' | 'right' | 'top' | 'bottom';

const SIDE: Record<SheetSide, string> = {
  left: 'miqaat-sheet-left inset-y-0 left-0 h-full w-80 max-w-[86vw] border-r rounded-r-2xl',
  right: 'miqaat-sheet-right inset-y-0 right-0 h-full w-80 max-w-[86vw] border-l rounded-l-2xl',
  top: 'miqaat-sheet-top inset-x-0 top-0 max-h-[85vh] border-b rounded-b-2xl',
  bottom: 'miqaat-sheet-bottom inset-x-0 bottom-0 max-h-[85vh] border-t rounded-t-2xl',
};

const SheetOverlay = React.forwardRef<
  React.ElementRef<typeof DialogPrimitive.Overlay>,
  React.ComponentPropsWithoutRef<typeof DialogPrimitive.Overlay>
>(({ className, ...props }, ref) => (
  <DialogPrimitive.Overlay
    ref={ref}
    className={cn(
      'miqaat-sheet-overlay fixed inset-0 z-50 bg-black/60 backdrop-blur-sm',
      className,
    )}
    {...props}
  />
));
SheetOverlay.displayName = DialogPrimitive.Overlay.displayName;

export const SheetContent = React.forwardRef<
  React.ElementRef<typeof DialogPrimitive.Content>,
  React.ComponentPropsWithoutRef<typeof DialogPrimitive.Content> & { side?: SheetSide }
>(({ side = 'bottom', className, children, ...props }, ref) => (
  <DialogPrimitive.Portal>
    <SheetOverlay />
    <DialogPrimitive.Content
      ref={ref}
      className={cn(
        'fixed z-50 flex flex-col overflow-y-auto bg-background shadow-xl',
        SIDE[side],
        className,
      )}
      {...props}
    >
      {children}
    </DialogPrimitive.Content>
  </DialogPrimitive.Portal>
));
SheetContent.displayName = DialogPrimitive.Content.displayName;

export const SheetTitle = React.forwardRef<
  React.ElementRef<typeof DialogPrimitive.Title>,
  React.ComponentPropsWithoutRef<typeof DialogPrimitive.Title>
>(({ className, ...props }, ref) => (
  <DialogPrimitive.Title ref={ref} className={cn('text-base font-semibold', className)} {...props} />
));
SheetTitle.displayName = DialogPrimitive.Title.displayName;

export const SheetDescription = React.forwardRef<
  React.ElementRef<typeof DialogPrimitive.Description>,
  React.ComponentPropsWithoutRef<typeof DialogPrimitive.Description>
>(({ className, ...props }, ref) => (
  <DialogPrimitive.Description ref={ref} className={cn('text-sm text-muted-foreground', className)} {...props} />
));
SheetDescription.displayName = DialogPrimitive.Description.displayName;
