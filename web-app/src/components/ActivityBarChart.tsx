import { BarChart3 } from 'lucide-react';
import { EmptyState } from './ui/EmptyState';

export interface ChartBarPoint {
  id: string | number;
  label: string;
  value: number;
  sublabel?: string;
}

interface ActivityBarChartProps {
  points: ChartBarPoint[];
  unit?: string;
  emptyTitle?: string;
  emptyDescription?: string;
}

export function ActivityBarChart({
  points,
  unit = 'km',
  emptyTitle = 'No activity data to chart',
  emptyDescription = 'Synced or logged sessions will populate this chart automatically.',
}: ActivityBarChartProps) {
  if (points.length === 0) {
    return (
      <EmptyState
        icon={<BarChart3 size={20} />}
        title={emptyTitle}
        description={emptyDescription}
        className="py-8"
      />
    );
  }

  const maxVal = Math.max(...points.map((p) => p.value), 0.1);

  return (
    <div className="space-y-3">
      <div className="flex items-end gap-2 sm:gap-3 h-44 pt-4">
        {points.map((point) => {
          const pct = Math.max(6, Math.round((point.value / maxVal) * 100));
          return (
            <div
              key={point.id}
              className="flex flex-1 flex-col items-center justify-end h-full min-w-0 group"
            >
              <span className="k-tabular mb-1.5 text-[10px] font-bold text-ink-gray opacity-85 group-hover:text-brand-primary transition-colors truncate">
                {point.value.toFixed(1)}
              </span>

              <div className="w-full max-w-[44px] flex-1 flex items-end rounded-t-lg bg-surface-elevated/60 overflow-hidden">
                <div
                  title={`${point.label}: ${point.value.toFixed(1)} ${unit}`}
                  style={{ height: `${pct}%` }}
                  className="w-full rounded-t-lg bg-brand-primary transition-all duration-300 group-hover:brightness-110"
                />
              </div>

              <span className="mt-2 w-full truncate text-center text-[10px] font-semibold text-ink-muted">
                {point.label}
              </span>
              {point.sublabel ? (
                <span className="w-full truncate text-center text-[9px] text-ink-gray">
                  {point.sublabel}
                </span>
              ) : null}
            </div>
          );
        })}
      </div>

      <div className="flex items-center justify-between border-t border-surface-subtle pt-2.5 text-[11px] text-ink-muted">
        <span>Showing {points.length} recent records</span>
        <span className="k-tabular font-semibold">
          Peak: {maxVal.toFixed(1)} {unit}
        </span>
      </div>
    </div>
  );
}
