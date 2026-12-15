import { useEffect, useId, type ReactNode } from 'react';
import { X } from 'lucide-react';
import { cn } from '../../utils/cn';
import { KinetraButton, KinetraIconButton } from './Button';

export interface ModalDialogProps {
  open: boolean;
  onClose: () => void;
  title: string;
  eyebrow?: string;
  description?: string;
  size?: 'sm' | 'md' | 'lg';
  footer?: ReactNode;
  children?: ReactNode;
}

const SIZE_CLASSES = {
  sm: 'max-w-md',
  md: 'max-w-lg',
  lg: 'max-w-2xl',
};

export function ModalDialog({
  open,
  onClose,
  title,
  eyebrow,
  description,
  size = 'md',
  footer,
  children,
}: ModalDialogProps) {
  const titleId = useId();

  useEffect(() => {
    if (!open) return;
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', handleKeyDown);
    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [open, onClose]);

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby={titleId}
    >
      <div
        className="fixed inset-0 bg-black/50 backdrop-blur-[2px]"
        onClick={onClose}
        aria-hidden="true"
      />

      <div
        className={cn(
          'relative z-10 w-full rounded-k-card border border-surface-border bg-surface-card p-6 shadow-k-elevated animate-k-dialog-in',
          SIZE_CLASSES[size],
        )}
      >
        <div className="flex items-start justify-between gap-4">
          <div>
            {eyebrow ? <div className="k-eyebrow mb-1">{eyebrow}</div> : null}
            <h2 id={titleId} className="text-lg font-bold text-ink-primary">
              {title}
            </h2>
            {description ? (
              <p className="mt-1 text-sm text-ink-gray">{description}</p>
            ) : null}
          </div>
          <KinetraIconButton
            icon={<X size={16} />}
            label="Close dialog"
            variant="ghost"
            onClick={onClose}
          />
        </div>

        {children ? <div className="mt-4">{children}</div> : null}

        {footer ? (
          <div className="mt-6 flex flex-wrap items-center justify-end gap-2.5 border-t border-surface-subtle pt-4">
            {footer}
          </div>
        ) : null}
      </div>
    </div>
  );
}

export interface ConfirmDialogProps {
  open: boolean;
  onClose: () => void;
  onConfirm: () => void;
  title: string;
  description: string;
  confirmLabel?: string;
  cancelLabel?: string;
  tone?: 'primary' | 'danger';
  loading?: boolean;
}

export function ConfirmDialog({
  open,
  onClose,
  onConfirm,
  title,
  description,
  confirmLabel = 'Confirm',
  cancelLabel = 'Cancel',
  tone = 'primary',
  loading = false,
}: ConfirmDialogProps) {
  return (
    <ModalDialog
      open={open}
      onClose={onClose}
      title={title}
      description={description}
      size="sm"
      footer={
        <>
          <KinetraButton variant="outline" size="md" onClick={onClose}>
            {cancelLabel}
          </KinetraButton>
          <KinetraButton
            variant={tone === 'danger' ? 'danger' : 'primary'}
            size="md"
            loading={loading}
            onClick={onConfirm}
          >
            {confirmLabel}
          </KinetraButton>
        </>
      }
    />
  );
}
