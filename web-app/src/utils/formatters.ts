export function formatDurationSeconds(totalSeconds: number): string {
  const safe = Math.max(0, Math.round(totalSeconds));
  const hours = Math.floor(safe / 3600);
  const minutes = Math.floor((safe % 3600) / 60);
  const seconds = safe % 60;

  if (hours > 0) {
    return `${hours}h ${minutes.toString().padStart(2, '0')}m`;
  }
  if (minutes > 0) {
    return `${minutes}m ${seconds.toString().padStart(2, '0')}s`;
  }
  return `${seconds}s`;
}

export function formatDistanceKm(distanceKm: number): string {
  if (!Number.isFinite(distanceKm) || distanceKm <= 0) return '0.0';
  return distanceKm.toFixed(1);
}

export function computeAveragePace(
  totalDistanceKm: number,
  totalDurationSeconds: number,
): string {
  if (totalDistanceKm <= 0 || totalDurationSeconds <= 0) return '--:--';
  const secPerKm = totalDurationSeconds / totalDistanceKm;
  const mins = Math.floor(secPerKm / 60);
  const secs = Math.round(secPerKm % 60);
  return `${mins}:${secs.toString().padStart(2, '0')}`;
}

export function formatDateShort(raw?: string | null): string {
  if (!raw) return '—';
  const normalized = raw.includes('T') ? raw : raw.replace(' ', 'T');
  const parsed = new Date(normalized);
  if (Number.isNaN(parsed.getTime())) return raw;
  return parsed.toLocaleDateString(undefined, {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

export function formatCurrencyGbp(amount: number): string {
  if (!Number.isFinite(amount) || amount <= 0) return 'Free';
  return `£${amount.toFixed(2)}`;
}
