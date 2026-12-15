import type { ButtonHTMLAttributes, ReactNode } from 'react';
import { Loader2 } from 'lucide-react';
import { cn } from '../../utils/cn';

export type ButtonVariant = 'primary' | 'secondary' | 'outline' | 'ghost' | 'danger';
export type ButtonSize = 'sm' | 'md' | 'lg' | 'icon';

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: ButtonSize;
  loading?: boolean;
  fullWidth?: boolean;
  leftIcon?: ReactNode;
  rightIcon?: ReactNode;
}

const VARIANT_CLASSES: Record<ButtonVariant, string> = {
  primary:
    'bg-brand-primary text-brand-onPrimary border border-brand-primary hover:brightness-110 shadow-sm',
  secondary:
    'bg-surface-elevated text-ink-primary border border-surface-border hover:border-brand-primary/50',
  outline:
    'bg-surface-card text-ink-primary border border-surface-border hover:bg-surface-elevated hover:border-brand-primary/60',
  ghost:
    'bg-transparent text-ink-secondary border border-transparent hover:bg-surface-elevated hover:text-ink-primary',
  danger:
    'bg-status-danger text-white border border-status-danger hover:brightness-110',
};

const SIZE_CLASSES: Record<ButtonSize, string> = {
  sm: 'h-9 px-3.5 text-xs gap-1.5',
  md: 'h-10 px-4 text-sm gap-2',
  lg: 'h-12 px-6 text-[15px] gap-2',
  icon: 'h-9 w-9 p-0',
};

export function KinetraButton({
  variant = 'primary',
  size = 'md',
  loading = false,
  fullWidth = false,
  leftIcon,
  rightIcon,
  disabled,
  className,
  children,
  type = 'button',
  ...rest
}: ButtonProps) {
  return (
    <button
      type={type}
      disabled={disabled || loading}
      className={cn(
        'k-focus-ring inline-flex items-center justify-center rounded-k-button font-semibold transition-all duration-150 active:scale-[0.99] disabled:pointer-events-none disabled:opacity-50',
        VARIANT_CLASSES[variant],
        SIZE_CLASSES[size],
        fullWidth && 'w-full',
        className,
      )}
      {...rest}
    >
      {loading ? (
        <Loader2 size={size === 'sm' ? 14 : 16} className="animate-spin shrink-0" />
      ) : leftIcon ? (
        <span className="shrink-0 inline-flex">{leftIcon}</span>
      ) : null}
      {children ? <span className="truncate">{children}</span> : null}
      {!loading && rightIcon ? (
        <span className="shrink-0 inline-flex">{rightIcon}</span>
      ) : null}
    </button>
  );
}

export interface IconButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  icon: ReactNode;
  label: string;
  variant?: 'outline' | 'ghost' | 'surface';
}

export function KinetraIconButton({
  icon,
  label,
  variant = 'outline',
  className,
  type = 'button',
  ...rest
}: IconButtonProps) {
  const variantClass =
    variant === 'ghost'
      ? 'border-transparent bg-transparent text-ink-gray hover:bg-surface-elevated hover:text-ink-primary'
      : variant === 'surface'
        ? 'border-surface-border bg-surface-elevated text-ink-primary hover:border-brand-primary'
        : 'border-surface-border bg-surface-card text-ink-secondary hover:border-brand-primary hover:text-brand-primary';

  return (
    <button
      type={type}
      aria-label={label}
      title={label}
      className={cn(
        'k-focus-ring inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-k-chip border transition-colors duration-150 active:scale-[0.97]',
        variantClass,
        className,
      )}
      {...rest}
    >
      {icon}
    </button>
  );
}
