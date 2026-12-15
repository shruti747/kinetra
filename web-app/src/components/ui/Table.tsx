import { useState, type ReactNode } from 'react';
import { ArrowDown, ArrowUp, ArrowUpDown } from 'lucide-react';
import { cn } from '../../utils/cn';
import { EmptyState } from './EmptyState';
import { TableSkeleton } from './Skeleton';

export interface DataTableColumn<T> {
  key: string;
  header: string;
  align?: 'left' | 'right';
  numeric?: boolean;
  sortValue?: (row: T) => string | number;
  render: (row: T) => ReactNode;
  widthClass?: string;
}

export interface DataTableProps<T> {
  columns: DataTableColumn<T>[];
  data: T[];
  rowKey: (row: T, index: number) => string | number;
  isLoading?: boolean;
  emptyTitle?: string;
  emptyDescription?: string;
  emptyAction?: ReactNode;
  onRowClick?: (row: T) => void;
  className?: string;
}

export function DataTable<T>({
  columns,
  data,
  rowKey,
  isLoading = false,
  emptyTitle = 'No records available',
  emptyDescription = 'Records matching this view will appear here once loaded.',
  emptyAction,
  onRowClick,
  className,
}: DataTableProps<T>) {
  const [sortState, setSortState] = useState<{
    key: string;
    direction: 'asc' | 'desc';
  } | null>(null);

  const sortedData = (() => {
    if (!sortState) return data;
    const col = columns.find((c) => c.key === sortState.key);
    if (!col?.sortValue) return data;
    const getVal = col.sortValue;
    return [...data].sort((a, b) => {
      const av = getVal(a);
      const bv = getVal(b);
      if (av === bv) return 0;
      const cmp = av > bv ? 1 : -1;
      return sortState.direction === 'asc' ? cmp : -cmp;
    });
  })();

  const toggleSort = (key: string) => {
    setSortState((prev) => {
      if (!prev || prev.key !== key) return { key, direction: 'asc' };
      if (prev.direction === 'asc') return { key, direction: 'desc' };
      return null;
    });
  };

  return (
    <div
      className={cn(
        'overflow-hidden rounded-k-card border border-surface-border bg-surface-card shadow-k-card',
        className,
      )}
    >
      {isLoading ? (
        <TableSkeleton rows={4} columns={Math.max(columns.length, 3)} />
      ) : sortedData.length === 0 ? (
        <EmptyState
          title={emptyTitle}
          description={emptyDescription}
          action={emptyAction}
        />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full border-collapse text-left text-sm">
            <thead>
              <tr className="border-b border-surface-border bg-surface-elevated/65">
                {columns.map((col) => {
                  const isSorted = sortState?.key === col.key;
                  return (
                    <th
                      key={col.key}
                      scope="col"
                      className={cn(
                        'px-4 py-3 text-[11px] font-bold uppercase tracking-[0.09em] text-ink-gray whitespace-nowrap',
                        col.align === 'right' && 'text-right',
                        col.widthClass,
                      )}
                    >
                      {col.sortValue ? (
                        <button
                          type="button"
                          onClick={() => toggleSort(col.key)}
                          className={cn(
                            'inline-flex items-center gap-1 hover:text-ink-primary transition-colors',
                            col.align === 'right' && 'flex-row-reverse',
                          )}
                        >
                          <span>{col.header}</span>
                          {isSorted ? (
                            sortState.direction === 'asc' ? (
                              <ArrowUp size={13} className="text-brand-primary" />
                            ) : (
                              <ArrowDown size={13} className="text-brand-primary" />
                            )
                          ) : (
                            <ArrowUpDown size={12} className="opacity-50" />
                          )}
                        </button>
                      ) : (
                        col.header
                      )}
                    </th>
                  );
                })}
              </tr>
            </thead>
            <tbody className="divide-y divide-surface-subtle">
              {sortedData.map((row, idx) => (
                <tr
                  key={rowKey(row, idx)}
                  onClick={onRowClick ? () => onRowClick(row) : undefined}
                  className={cn(
                    'transition-colors duration-100',
                    onRowClick
                      ? 'cursor-pointer hover:bg-surface-elevated/70'
                      : 'hover:bg-surface-elevated/40',
                  )}
                >
                  {columns.map((col) => (
                    <td
                      key={col.key}
                      className={cn(
                        'px-4 py-3.5 text-ink-primary align-middle',
                        col.align === 'right' && 'text-right',
                        col.numeric && 'k-tabular font-medium',
                      )}
                    >
                      {col.render(row)}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
