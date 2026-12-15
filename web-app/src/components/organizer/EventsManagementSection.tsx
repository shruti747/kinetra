import { useMemo, useState } from 'react';
import {
  BarChart3,
  CheckCircle2,
  ClipboardCheck,
  Edit3,
  Search,
  Send,
  Users,
  XCircle,
} from 'lucide-react';
import {
  DataTable,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
  type DataTableColumn,
} from '../ui';
import { normalizeAxiosError, organizerService } from '../../services';
import type { OrganizerEventDto } from '../../services/organizerService';
import { formatDateShort } from '../../utils/formatters';
import { EventApprovalBadge } from './StatusBadgeHelpers';

const EVENT_FILTERS = [
  { key: 'all', label: 'All Events' },
  { key: 'draft', label: 'Draft' },
  { key: 'pending_review', label: 'Pending Review' },
  { key: 'approved', label: 'Approved' },
  { key: 'registration_open', label: 'Registration Open' },
  { key: 'registration_closed', label: 'Registration Closed' },
  { key: 'completed', label: 'Completed' },
  { key: 'rejected', label: 'Rejected' },
  { key: 'cancelled', label: 'Cancelled' },
];

interface Props {
  events: OrganizerEventDto[];
  isLoading: boolean;
  onRefresh: () => Promise<void>;
  onEditEvent: (event: OrganizerEventDto) => void;
  onSelectEventSection: (
    eventId: number,
    section: 'participants' | 'checkin' | 'analytics',
  ) => void;
}

export function EventsManagementSection({
  events,
  isLoading,
  onRefresh,
  onEditEvent,
  onSelectEventSection,
}: Props) {
  const [statusFilter, setStatusFilter] = useState('all');
  const [search, setSearch] = useState('');
  const [actionBusyId, setActionBusyId] = useState<number | null>(null);
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; text: string } | null>(
    null,
  );

  const filteredEvents = useMemo(() => {
    const q = search.trim().toLowerCase();
    return events.filter((ev) => {
      const matchesStatus =
        statusFilter === 'all' ||
        (statusFilter === 'pending_review'
          ? ['submitted', 'pending_approval', 'more_info_required'].includes(
              ev.approval_status,
            )
          : ev.approval_status === statusFilter);
      const matchesSearch =
        !q ||
        ev.title.toLowerCase().includes(q) ||
        ev.venue.toLowerCase().includes(q) ||
        ev.sport.toLowerCase().includes(q) ||
        (ev.city ?? '').toLowerCase().includes(q);
      return matchesStatus && matchesSearch;
    });
  }, [events, search, statusFilter]);

  const runAction = async (
    eventId: number,
    action: 'submit_review' | 'publish' | 'cancel' | 'close_registration' | 'reopen_registration' | 'complete',
    reason?: string,
  ) => {
    setFeedback(null);
    setActionBusyId(eventId);
    try {
      const res = await organizerService.saveEvent({
        action,
        event_id: eventId,
        reason,
      });
      setFeedback({ tone: 'success', text: res.message || 'Event updated.' });
      await onRefresh();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setActionBusyId(null);
    }
  };

  const columns: DataTableColumn<OrganizerEventDto>[] = [
    {
      key: 'title',
      header: 'Event',
      sortValue: (row) => row.title,
      render: (row) => (
        <div>
          <div className="font-semibold text-ink-primary">{row.title}</div>
          <div className="text-xs text-ink-muted">
            {row.venue}
            {row.city ? ` • ${row.city}, ${row.state ?? ''}` : ''}
          </div>
          {row.rejection_reason && ['rejected', 'more_info_required', 'cancelled'].includes(row.approval_status) ? (
            <div className="mt-1 text-xs text-red-400">
              Note: {row.rejection_reason}
            </div>
          ) : null}
        </div>
      ),
    },
    {
      key: 'sport',
      header: 'Sport',
      render: (row) => <KinetraBadge size="sm">{row.sport}</KinetraBadge>,
    },
    {
      key: 'event_date',
      header: 'Date',
      sortValue: (row) => row.event_date,
      render: (row) => formatDateShort(row.event_date),
    },
    {
      key: 'approval_status',
      header: 'Workflow Status',
      render: (row) => <EventApprovalBadge status={row.approval_status} />,
    },
    {
      key: 'registration_count',
      header: 'Registrations',
      align: 'right',
      numeric: true,
      render: (row) => (
        <span>
          {row.registration_count}
          {row.max_capacity != null ? ` / ${row.max_capacity}` : ''}
        </span>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (row) => (
        <div className="flex flex-wrap gap-1.5">
          {['draft', 'rejected', 'more_info_required'].includes(row.approval_status) ? (
            <>
              <KinetraButton
                size="sm"
                variant="outline"
                leftIcon={<Edit3 size={12} />}
                onClick={() => onEditEvent(row)}
              >
                Edit
              </KinetraButton>
              <KinetraButton
                size="sm"
                loading={actionBusyId === row.id}
                leftIcon={<Send size={12} />}
                onClick={() => void runAction(row.id, 'submit_review')}
              >
                Submit
              </KinetraButton>
            </>
          ) : null}

          {row.approval_status === 'approved' ? (
            <KinetraButton
              size="sm"
              loading={actionBusyId === row.id}
              leftIcon={<CheckCircle2 size={12} />}
              onClick={() => void runAction(row.id, 'publish')}
            >
              Publish
            </KinetraButton>
          ) : null}

          <KinetraButton
            size="sm"
            variant="outline"
            leftIcon={<Users size={12} />}
            onClick={() => onSelectEventSection(row.id, 'participants')}
          >
            Roster
          </KinetraButton>

          <KinetraButton
            size="sm"
            variant="outline"
            leftIcon={<ClipboardCheck size={12} />}
            onClick={() => onSelectEventSection(row.id, 'checkin')}
          >
            Check-in
          </KinetraButton>

          <KinetraButton
            size="sm"
            variant="outline"
            leftIcon={<BarChart3 size={12} />}
            onClick={() => onSelectEventSection(row.id, 'analytics')}
          >
            Analytics
          </KinetraButton>

          {['published', 'registration_open'].includes(row.approval_status) ? (
            <KinetraButton
              size="sm"
              variant="outline"
              loading={actionBusyId === row.id}
              leftIcon={<XCircle size={12} />}
              onClick={() => void runAction(row.id, 'cancel', 'Cancelled by organizer')}
            >
              Cancel
            </KinetraButton>
          ) : null}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-4">
      {feedback ? <KinetraBanner tone={feedback.tone}>{feedback.text}</KinetraBanner> : null}

      <KinetraCard padding="md">
        <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex flex-wrap gap-1.5">
            {EVENT_FILTERS.map((f) => (
              <button
                key={f.key}
                type="button"
                onClick={() => setStatusFilter(f.key)}
                className={`rounded-full px-3 py-1 text-xs font-semibold transition ${
                  statusFilter === f.key
                    ? 'bg-brand-primary text-white'
                    : 'bg-white/5 text-ink-gray hover:text-ink-primary'
                }`}
              >
                {f.label}
              </button>
            ))}
          </div>

          <div className="w-full lg:w-64">
            <KinetraInput
              label=""
              placeholder="Search event, venue, city..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              leadingIcon={<Search size={14} />}
            />
          </div>
        </div>
      </KinetraCard>

      <DataTable
        columns={columns}
        data={filteredEvents}
        rowKey={(row) => row.id}
        isLoading={isLoading}
        emptyTitle="No events yet"
        emptyDescription="Create your first sports event from the Create Event tab to submit it for KINETRA approval."
      />
    </div>
  );
}
