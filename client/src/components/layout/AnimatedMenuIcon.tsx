import { cn } from '@/lib/cn';

/**
 * Hamburger ↔ close icon. Three strokes that animate into an X when `open`:
 * the top and bottom bars slide to the middle and rotate ±45°, the middle
 * bar fades out. Pure SVG + inline transforms (transform-box: fill-box so
 * each bar rotates about its own centre), no animation library.
 */
export function AnimatedMenuIcon({
  open,
  className,
}: {
  open: boolean;
  className?: string;
}) {
  const bar = (transform: string, extra?: React.CSSProperties): React.CSSProperties => ({
    transformBox: 'fill-box',
    transformOrigin: 'center',
    transition: 'transform 260ms cubic-bezier(0.4, 0, 0.2, 1), opacity 180ms ease',
    transform,
    ...extra,
  });

  return (
    <svg
      viewBox="0 0 24 24"
      className={cn('h-5 w-5', className)}
      fill="none"
      stroke="currentColor"
      strokeWidth={2}
      strokeLinecap="round"
      aria-hidden
    >
      <line x1="3" y1="6" x2="21" y2="6"
        style={bar(open ? 'translateY(6px) rotate(45deg)' : 'none')} />
      <line x1="3" y1="12" x2="21" y2="12"
        style={bar('none', { opacity: open ? 0 : 1 })} />
      <line x1="3" y1="18" x2="21" y2="18"
        style={bar(open ? 'translateY(-6px) rotate(-45deg)' : 'none')} />
    </svg>
  );
}
