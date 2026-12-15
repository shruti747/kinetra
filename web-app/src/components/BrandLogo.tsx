import { cn } from '../utils/cn';

interface BrandLogoProps {
  compact?: boolean;
  subtitle?: string;
  badgeStyle?: 'matte' | 'maroon';
  className?: string;
}

export function KinetraEmblem({
  size = 24,
  color = 'currentColor',
}: {
  size?: number;
  color?: string;
}) {
  return (
    <svg width={size} height={size} viewBox="0 0 96 96" fill="none" aria-hidden="true">
      <path
        fill={color}
        d="M18,12 L33,12 L33,43.5 L59.5,12 L78,12 L47.5,48 L78,84 L59.5,84 L33,52.5 L33,84 L18,84 Z"
      />
    </svg>
  );
}

export function BrandLogo({
  compact = false,
  subtitle = 'Motion Telemetry',
  badgeStyle = 'maroon',
  className,
}: BrandLogoProps) {
  const isMatte = badgeStyle === 'matte';

  return (
    <div className={cn('inline-flex items-center gap-3 select-none', className)}>
      <div
        className={cn(
          'flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border transition-colors',
          isMatte
            ? 'bg-[#0A0A0A] border-surface-border text-brand-maroon'
            : 'bg-brand-primary border-brand-primary text-brand-onPrimary',
        )}
      >
        <KinetraEmblem
          size={22}
          color={isMatte ? '#85002B' : 'currentColor'}
        />
      </div>

      {!compact ? (
        <div className="min-w-0">
          <div className="text-[16px] font-extrabold tracking-[0.22em] text-ink-primary leading-none">
            KINETRA
          </div>
          {subtitle ? (
            <div className="mt-1 text-[10px] font-bold uppercase tracking-[0.14em] text-brand-primary leading-none">
              {subtitle}
            </div>
          ) : null}
        </div>
      ) : null}
    </div>
  );
}
