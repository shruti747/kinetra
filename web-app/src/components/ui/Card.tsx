import type { HTMLAttributes, ReactNode } from 'react';
import { cn } from '../../utils/cn';

export interface KinetraCardProps extends HTMLAttributes<HTMLDivElement> {
  variant?: 'default' | 'elevated' | 'tinted' | 'interactive';
  padding?: 'none' | 'sm' | 'md' | 'lg';
}

const PADDING_CLASSES = {
  none: '',
  sm: 'p-4',
  md: 'p-5',
  lg: 'p-6',
};

export function KinetraCard({
  variant = 'default',
  padding = 'md',
  className,
  children,
  ...rest
}: KinetraCardProps) {
  const variantClasses =
    variant === 'tinted'
      ? 'bg-brand-tint/90 border-brand-primary/20 backdrop-blur-sm'
      : variant === 'elevated'
        ? 'bg-surface-elevated/95 border-surface-border/85 shadow-k-card backdrop-blur-sm'
        : variant === 'interactive'
          ? 'bg-surface-card/90 border-surface-border/80 shadow-k-card backdrop-blur-sm hover:border-brand-primary/40 hover:bg-surface-elevated/70 transition-all duration-150 cursor-pointer'
          : 'bg-surface-card/90 border-surface-border/80 shadow-k-card backdrop-blur-sm';

  return (
    <div
      className={cn(
        'rounded-k-card border',
        variantClasses,
        PADDING_CLASSES[padding],
        className,
      )}
      {...rest}
    >
      {children}
    </div>
  );
}

export interface MetricCardProps {
  label: string;
  value: string | number;
  unit?: string;
  subtext?: string;
  delta?: string;
  deltaTone?: 'positive' | 'negative' | 'neutral';
  icon?: ReactNode;
  className?: string;
}

export function MetricCard({
  label,
  value,
  unit,
  subtext,
  delta,
  deltaTone = 'neutral',
  icon,
  className,
}: MetricCardProps) {
  const deltaColor =
    deltaTone === 'positive'
      ? 'text-status-success bg-status-success/10'
      : deltaTone === 'negative'
        ? 'text-status-danger bg-status-danger/10'
        : 'text-ink-gray bg-surface-elevated';

  return (
    <KinetraCard padding="md" className={className}>
      <div className="flex items-center justify-between gap-2">
        <span className="k-eyebrow">{label}</span>
        {icon ? <span className="text-brand-primary">{icon}</span> : null}
      </div>

      <div className="mt-2.5 flex items-baseline gap-1.5">
        <span className="k-tabular text-2xl font-extrabold tracking-tight text-ink-primary">
          {value}
        </span>
        {unit ? (
          <span className="text-xs font-bold text-brand-primary">{unit}</span>
        ) : null}
      </div>

      {(subtext || delta) ? (
        <div className="mt-2 flex items-center justify-between gap-2">
          {subtext ? (
            <span className="text-xs text-ink-muted truncate">{subtext}</span>
          ) : (
            <span />
          )}
          {delta ? (
            <span
              className={cn(
                'k-tabular rounded-full px-2 py-0.5 text-[11px] font-bold',
                deltaColor,
              )}
            >
              {delta}
            </span>
          ) : null}
        </div>
      ) : null}
    </KinetraCard>
  );
}

export interface SectionHeaderProps {
  title: string;
  eyebrow?: string;
  action?: ReactNode;
  className?: string;
}

export function SectionHeader({
  title,
  eyebrow,
  action,
  className,
}: SectionHeaderProps) {
  return (
    <div className={cn('flex items-end justify-between gap-4', className)}>
      <div>
        {eyebrow ? <div className="k-eyebrow mb-1">{eyebrow}</div> : null}
        <h2 className="text-lg font-bold text-ink-primary">{title}</h2>
      </div>
      {action ? <div className="shrink-0">{action}</div> : null}
    </div>
  );
}
