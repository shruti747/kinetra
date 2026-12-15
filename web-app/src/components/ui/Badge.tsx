import type { ReactNode } from 'react';
import { cn } from '../../utils/cn';

export type BadgeTone = 'brand' | 'neutral' | 'success' | 'warning' | 'danger' | 'dark';

export interface KinetraBadgeProps {
  tone?: BadgeTone;
  size?: 'sm' | 'md';
  icon?: ReactNode;
  children: ReactNode;
  className?: string;
}

const TONE_CLASSES: Record<BadgeTone, string> = {
  brand: 'bg-brand-tint text-brand-primary border-brand-primary/25',
  neutral: 'bg-surface-elevated text-ink-secondary border-surface-border',
  success: 'bg-status-success/10 text-status-success border-status-success/25',
  warning: 'bg-status-warning/10 text-status-warning border-status-warning/25',
  danger: 'bg-status-danger/10 text-status-danger border-status-danger/25',
  dark: 'bg-[#0A0A0A] text-white border-zinc-800',
};

export function KinetraBadge({
  tone = 'neutral',
  size = 'md',
  icon,
  children,
  className,
}: KinetraBadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 rounded-full border font-bold tracking-[0.03em] whitespace-nowrap',
        size === 'sm' ? 'px-2 py-0.5 text-[10px]' : 'px-2.5 py-1 text-[11px]',
        TONE_CLASSES[tone],
        className,
      )}
    >
      {icon}
      {children}
    </span>
  );
}

export function ProgressTrack({
  value,
  max = 100,
  height = 6,
  className,
}: {
  value: number;
  max?: number;
  height?: number;
  className?: string;
}) {
  const pct = Math.max(0, Math.min(100, (value / (max || 1)) * 100));
  return (
    <div
      role="progressbar"
      aria-valuenow={Math.round(pct)}
      aria-valuemin={0}
      aria-valuemax={100}
      style={{ height }}
      className={cn(
        'w-full overflow-hidden rounded-full bg-surface-elevated',
        className,
      )}
    >
      <div
        className="h-full rounded-full bg-brand-primary transition-all duration-300"
        style={{ width: `${pct}%` }}
      />
    </div>
  );
}
