import { useEffect } from 'react';
import {
  AlertCircle,
  AlertTriangle,
  CheckCircle2,
  Info,
  X,
} from 'lucide-react';
import { useAppStore } from '../../hooks/useAppStore';
import type { ToastItem, ToastTone } from '../../types/common';
import { cn } from '../../utils/cn';

const TONE_STYLES: Record<
  ToastTone,
  { accent: string; icon: typeof CheckCircle2 }
> = {
  success: { accent: 'text-status-success border-status-success/30', icon: CheckCircle2 },
  error: { accent: 'text-status-danger border-status-danger/30', icon: AlertCircle },
  warning: { accent: 'text-status-warning border-status-warning/30', icon: AlertTriangle },
  info: { accent: 'text-brand-primary border-brand-primary/30', icon: Info },
};

function ToastRow({
  item,
  onDismiss,
}: {
  item: ToastItem;
  onDismiss: (id: string) => void;
}) {
  useEffect(() => {
    const ms = item.durationMs ?? 4200;
    const timer = window.setTimeout(() => onDismiss(item.id), ms);
    return () => window.clearTimeout(timer);
  }, [item.id, item.durationMs, onDismiss]);

  const { accent, icon: Icon } = TONE_STYLES[item.tone];

  return (
    <div
      role="status"
      className={cn(
        'pointer-events-auto flex w-full max-w-sm items-start gap-3 rounded-k-card border bg-surface-card p-3.5 shadow-k-elevated animate-k-toast-in',
        accent,
      )}
    >
      <Icon size={18} className="mt-0.5 shrink-0" />
      <div className="min-w-0 flex-1">
        <div className="text-xs font-bold text-ink-primary">{item.title}</div>
        {item.description ? (
          <p className="mt-0.5 text-xs text-ink-gray leading-relaxed">
            {item.description}
          </p>
        ) : null}
      </div>
      <button
        type="button"
        onClick={() => onDismiss(item.id)}
        aria-label="Dismiss notification"
        className="rounded-lg p-1 text-ink-muted hover:bg-surface-elevated hover:text-ink-primary transition-colors"
      >
        <X size={14} />
      </button>
    </div>
  );
}

export function ToastViewport() {
  const { state, dismissToast } = useAppStore();

  if (state.toasts.length === 0) return null;

  return (
    <div
      aria-live="polite"
      aria-atomic="false"
      className="pointer-events-none fixed inset-x-4 top-4 z-50 flex flex-col items-center gap-2.5 sm:inset-x-auto sm:top-auto sm:bottom-5 sm:right-5 sm:items-end"
    >
      {state.toasts.map((toast) => (
        <ToastRow key={toast.id} item={toast} onDismiss={dismissToast} />
      ))}
    </div>
  );
}
