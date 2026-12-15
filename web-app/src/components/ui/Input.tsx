import {
  useId,
  useState,
  type InputHTMLAttributes,
  type ReactNode,
  type SelectHTMLAttributes,
  type TextareaHTMLAttributes,
} from 'react';
import { Eye, EyeOff } from 'lucide-react';
import { cn } from '../../utils/cn';

interface SharedFieldProps {
  label?: string;
  error?: string | null;
  hint?: string;
}

export interface KinetraInputProps
  extends SharedFieldProps,
    Omit<InputHTMLAttributes<HTMLInputElement>, 'id'> {
  leadingIcon?: ReactNode;
  trailingIcon?: ReactNode;
  isPassword?: boolean;
}

export function KinetraInput({
  label,
  error,
  hint,
  leadingIcon,
  trailingIcon,
  isPassword = false,
  type = 'text',
  className,
  ...rest
}: KinetraInputProps) {
  const id = useId();
  const [revealed, setRevealed] = useState(false);

  const resolvedType = isPassword ? (revealed ? 'text' : 'password') : type;

  return (
    <div className="flex flex-col gap-1.5">
      {label ? (
        <label htmlFor={id} className="text-xs font-semibold text-ink-secondary">
          {label}
        </label>
      ) : null}

      <div
        className={cn(
          'relative flex items-center rounded-k-chip border bg-surface-input transition-all duration-150 focus-within:ring-2',
          error
            ? 'border-status-danger focus-within:border-status-danger focus-within:ring-status-danger/20'
            : 'border-surface-border focus-within:border-brand-primary focus-within:ring-brand-primary/20',
        )}
      >
        {leadingIcon ? (
          <span className="pointer-events-none absolute left-3.5 text-ink-muted inline-flex">
            {leadingIcon}
          </span>
        ) : null}

        <input
          id={id}
          type={resolvedType}
          aria-invalid={Boolean(error)}
          className={cn(
            'w-full bg-transparent py-2.5 text-sm text-ink-primary placeholder:text-ink-muted focus:outline-none disabled:cursor-not-allowed disabled:opacity-60',
            leadingIcon ? 'pl-10' : 'pl-3.5',
            isPassword || trailingIcon ? 'pr-10' : 'pr-3.5',
            className,
          )}
          {...rest}
        />

        {isPassword ? (
          <button
            type="button"
            onClick={() => setRevealed((prev) => !prev)}
            aria-label={revealed ? `Hide ${label}` : `Show ${label}`}
            className="absolute right-2 rounded-lg p-1.5 text-ink-muted hover:bg-surface-elevated hover:text-ink-primary transition-colors"
          >
            {revealed ? <EyeOff size={16} /> : <Eye size={16} />}
          </button>
        ) : trailingIcon ? (
          <span className="pointer-events-none absolute right-3.5 text-ink-muted inline-flex">
            {trailingIcon}
          </span>
        ) : null}
      </div>

      {error ? (
        <p className="text-xs font-medium text-status-danger">{error}</p>
      ) : hint ? (
        <p className="text-xs text-ink-gray">{hint}</p>
      ) : null}
    </div>
  );
}

export interface KinetraTextareaProps
  extends SharedFieldProps,
    Omit<TextareaHTMLAttributes<HTMLTextAreaElement>, 'id'> {}

export function KinetraTextarea({
  label,
  error,
  hint,
  rows = 3,
  className,
  ...rest
}: KinetraTextareaProps) {
  const id = useId();
  return (
    <div className="flex flex-col gap-1.5">
      {label ? (
        <label htmlFor={id} className="text-xs font-semibold text-ink-secondary">
          {label}
        </label>
      ) : null}
      <textarea
        id={id}
        rows={rows}
        aria-invalid={Boolean(error)}
        className={cn(
          'w-full rounded-k-chip border bg-surface-input px-3.5 py-2.5 text-sm text-ink-primary placeholder:text-ink-muted transition-all duration-150 focus:outline-none focus:ring-2',
          error
            ? 'border-status-danger focus:border-status-danger focus:ring-status-danger/20'
            : 'border-surface-border focus:border-brand-primary focus:ring-brand-primary/20',
          className,
        )}
        {...rest}
      />
      {error ? (
        <p className="text-xs font-medium text-status-danger">{error}</p>
      ) : hint ? (
        <p className="text-xs text-ink-gray">{hint}</p>
      ) : null}
    </div>
  );
}

export interface KinetraSelectOption {
  value: string;
  label: string;
}

export interface KinetraSelectProps
  extends SharedFieldProps,
    Omit<SelectHTMLAttributes<HTMLSelectElement>, 'id'> {
  options: KinetraSelectOption[];
}

export function KinetraSelect({
  label,
  error,
  hint,
  options,
  className,
  ...rest
}: KinetraSelectProps) {
  const id = useId();
  return (
    <div className="flex flex-col gap-1.5">
      {label ? (
        <label htmlFor={id} className="text-xs font-semibold text-ink-secondary">
          {label}
        </label>
      ) : null}
      <select
        id={id}
        aria-invalid={Boolean(error)}
        className={cn(
          'w-full rounded-k-chip border bg-surface-input px-3.5 py-2.5 text-sm text-ink-primary transition-all duration-150 focus:outline-none focus:ring-2',
          error
            ? 'border-status-danger focus:border-status-danger focus:ring-status-danger/20'
            : 'border-surface-border focus:border-brand-primary focus:ring-brand-primary/20',
          className,
        )}
        {...rest}
      >
        {options.map((opt) => (
          <option key={opt.value} value={opt.value}>
            {opt.label}
          </option>
        ))}
      </select>
      {error ? (
        <p className="text-xs font-medium text-status-danger">{error}</p>
      ) : hint ? (
        <p className="text-xs text-ink-gray">{hint}</p>
      ) : null}
    </div>
  );
}
