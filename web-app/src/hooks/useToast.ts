import { useCallback, useMemo } from 'react';
import type { ToastTone } from '../types/common';
import { useAppStore } from './useAppStore';

export function useToast() {
  const { enqueueToast, dismissToast } = useAppStore();

  const notify = useCallback(
    (tone: ToastTone, title: string, description?: string, durationMs = 4200) => {
      return enqueueToast({ tone, title, description, durationMs });
    },
    [enqueueToast],
  );

  return useMemo(
    () => ({
      success: (title: string, description?: string) =>
        notify('success', title, description),
      error: (title: string, description?: string) =>
        notify('error', title, description),
      warning: (title: string, description?: string) =>
        notify('warning', title, description),
      info: (title: string, description?: string) =>
        notify('info', title, description),
      dismiss: dismissToast,
    }),
    [notify, dismissToast],
  );
}
