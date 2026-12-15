import { useCallback, useEffect, useState } from 'react';
import { BarChart3, Calendar, CheckCircle2, CreditCard, Users } from 'lucide-react';
import { ActivityBarChart } from '../ActivityBarChart';
import {
  DataTable,
  KinetraBanner,
  KinetraCard,
  MetricCard,
  type DataTableColumn,
} from '../ui';
import { normalizeAxiosError, organizerService } from '../../services';
import type {
  OrganizerAnalyticsResponse,
  OrganizerEventDto,
} from '../../services/organizerService';
import { formatDateShort } from '../../utils/formatters';
import { EventApprovalBadge } from './StatusBadgeHelpers';

interface Props {
  events: OrganizerEventDto[];
  selectedEventId: number | null;
  onSelectEventId: (id: number | null) => void;
}

export function EventAnalyticsSection({
  events,
  selectedEventId,
  onSelectEventId,
}: Props) {
  const [sportFilter, setSportFilter] = useState('all');
  const [data, setData] = useState<OrganizerAnalyticsResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loadAnalytics = useCallback(async () => {
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await organizerService.getAnalytics({
        event_id: selectedEventId ?? undefined,
        sport: sportFilter !== 'all' ? sportFilter : undefined,
      });
      setData(res);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, [selectedEventId, sportFilter]);

  useEffect(() => {
    void loadAnalytics();
  }, [loadAnalytics]);

  const summary = data?.summary ?? {
    total_events: 0,
    published_events: 0,
    pending_approvals: 0,
    total_registrations: 0,
    confirmed_registrations: 0,
    cancelled_registrations: 0,
    checked_in_participants: 0,
  };

  const trendPoints = (data?.registration_trends ?? []).map((t, idx) => ({
    id: idx,
    label: t.date.slice(5),
    value: t.registrations,
    sublabel: t.date,
  }));

  const categoryPoints = (data?.category_distribution ?? []).map((c, idx) => ({
    id: idx,
    label: c.sport,
    value: c.registrations,
    sublabel: 'confirmed',
  }));

  const comparisonColumns: DataTableColumn<
    OrganizerAnalyticsResponse['event_comparison'][number]
  >[] = [
    {
      key: 'title',
      header: 'Event',
      render: (row) => (
        <div>
          <div className="font-semibold text-ink-primary">{row.title}</div>
          <div className="text-xs text-ink-muted">{formatDateShort(row.event_date)}</div>
        </div>
      ),
    },
    {
      key: 'sport',
      header: 'Sport',
      render: (row) => row.sport,
    },
    {
      key: 'approval_status',
      header: 'Status',
      render: (row) => <EventApprovalBadge status={row.approval_status} />,
    },
    {
      key: 'confirmed_registrations',
      header: 'Confirmed',
      align: 'right',
      numeric: true,
      render: (row) => row.confirmed_registrations,
    },
    {
      key: 'cancelled_registrations',
      header: 'Cancelled',
      align: 'right',
      numeric: true,
      render: (row) => row.cancelled_registrations,
    },
    {
      key: 'checked_in_count',
      header: 'Checked In',
      align: 'right',
      numeric: true,
      render: (row) => row.checked_in_count,
    },
  ];

  return (
    <div className="space-y-6">
      <KinetraCard padding="md">
        <div className="grid gap-3 sm:grid-cols-2">
          <div>
            <label className="mb-1 block text-xs font-semibold text-ink-gray">Filter by Event</label>
            <select
              className="k-input w-full"
              value={selectedEventId ?? ''}
              onChange={(e) => onSelectEventId(e.target.value ? Number(e.target.value) : null)}
            >
              <option value="">All My Events</option>
              {events.map((ev) => (
                <option key={ev.id} value={ev.id}>{ev.title}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-xs font-semibold text-ink-gray">Sport Category</label>
            <select
              className="k-input w-full"
              value={sportFilter}
              onChange={(e) => setSportFilter(e.target.value)}
            >
              <option value="all">All Sports</option>
              <option value="Running">Running</option>
              <option value="Walking">Walking</option>
              <option value="Cycling">Cycling</option>
              <option value="Marathon">Marathon</option>
              <option value="Swimming">Swimming</option>
              <option value="Triathlon">Triathlon</option>
            </select>
          </div>
        </div>
      </KinetraCard>

      {errorMsg ? <KinetraBanner tone="error">{errorMsg}</KinetraBanner> : null}

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <MetricCard label="Total Events" value={summary.total_events} subtext={`${summary.published_events} published`} icon={<Calendar size={16} />} />
        <MetricCard label="Confirmed Registrations" value={summary.confirmed_registrations} subtext={`${summary.cancelled_registrations} cancelled`} icon={<Users size={16} />} />
        <MetricCard label="Checked-In Participants" value={summary.checked_in_participants} icon={<CheckCircle2 size={16} />} />
        <MetricCard label="Pending Approvals" value={summary.pending_approvals} icon={<BarChart3 size={16} />} />
      </div>

      <KinetraCard padding="lg">
        <div className="flex items-center gap-2 mb-2">
          <CreditCard size={16} className="text-brand-primary" />
          <h4 className="text-base font-bold text-ink-primary">Revenue &amp; Registration Payments</h4>
        </div>
        {data?.payment_integration.configured ? (
          <p className="text-sm text-ink-gray">{data.payment_integration.message}</p>
        ) : (
          <KinetraBanner tone="info" title="Payment Integration Not Configured">
            {data?.payment_integration.message ||
              'No payment gateway is configured on the backend. Free event registrations work normally; no synthetic revenue figures are generated.'}
          </KinetraBanner>
        )}
      </KinetraCard>

      <div className="grid gap-6 lg:grid-cols-2">
        <KinetraCard padding="lg">
          <h4 className="mb-3 text-base font-bold text-ink-primary">Registration Trends</h4>
          <ActivityBarChart
            points={trendPoints}
            unit="regs"
            emptyTitle="No registration trend data yet"
            emptyDescription="Daily athlete registrations for your events will chart here."
          />
        </KinetraCard>
        <KinetraCard padding="lg">
          <h4 className="mb-3 text-base font-bold text-ink-primary">Sport Category Distribution</h4>
          <ActivityBarChart
            points={categoryPoints}
            unit="athletes"
            emptyTitle="No category breakdown yet"
            emptyDescription="Confirmed registrations grouped by sport will appear here."
          />
        </KinetraCard>
      </div>

      <DataTable
        columns={comparisonColumns}
        data={data?.event_comparison ?? []}
        rowKey={(row) => row.event_id}
        isLoading={isLoading}
        emptyTitle="No event performance records"
        emptyDescription="Create and publish events to compare registration and check-in performance."
      />
    </div>
  );
}
