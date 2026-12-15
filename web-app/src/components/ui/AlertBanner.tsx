import type { ReactNode } from 'react';
import { AlertCircle, AlertTriangle, CheckCircle2, Info } from 'lucide-react';
import { cn } from '../../utils/cn';

export type BannerTone = 'info' | 'success' | 'warning' | 'error';

export interface KinetraBannerProps {
  tone?: BannerTone;
  title?: string;
  children: ReactNode;
  action?: ReactNode;
  className?: string;
}

const BANNER_STYLES: Record<BannerTone, string> = {
  info: 'bg-brand-tint border-brand-primary/25 text-ink-primary',
  success: 'bg-status-success/10 border-status-success/30 text-ink-primary',
  warning: 'bg-status-warning/10 border-status-warning/30 text-ink-primary',
  error: 'bg-status-danger/10 border-status-danger/30 text-status-danger',
};

const ICON_COLORS: Record<BannerTone, string> = {
  info: 'text-brand-primary',
  success: 'text-status-success',
  warning: 'text-status-warning',
  error: 'text-status-danger',
};

export function KinetraBanner({
  tone = 'info',
  title,
  children,
  action,
  className,
}: KinetraBannerProps) {
  const Icon =
    tone === 'success'
      ? CheckCircle2
      : tone === 'warning'
        ? AlertTriangle
        : tone === 'error'
          ? AlertCircle
          : Info;

  return (
    <div
      role={tone === 'error' ? 'alert' : 'status'}
      className={cn(
        'flex flex-wrap items-start justify-between gap-3 rounded-k-chip border px-4 py-3 text-xs leading-relaxed',
        BANNER_STYLES[tone],
        className,
      )}
    >
      <div className="flex items-start gap-2.5 min-w-0 flex-1">
        <Icon size={16} className={cn('mt-0.5 shrink-0', ICON_COLORS[tone])} />
        <div className="min-w-0">
          {title ? <div className="font-bold mb-0.5">{title}</div> : null}
          <div className="text-ink-secondary">{children}</div>
        </div>
      </div>
      {action ? <div className="shrink-0">{action}</div> : null}
    </div>
  );
}
