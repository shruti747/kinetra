import { useCallback, useEffect, useState } from 'react';
import { Download, Search, XCircle } from 'lucide-react';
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
import type {
  OrganizerEventDto,
  OrganizerParticipantDto,
} from '../../services/organizerService';
import { formatDateShort } from '../../utils/formatters';

interface Props {
  events: OrganizerEventDto[];
  selectedEventId: number | null;
  onSelectEventId: (id: number) => void;
}

export function ParticipantsSection({
  events,
  selectedEventId,
  onSelectEventId,
}: Props) {
  const [participants, setParticipants] = useState<OrganizerParticipantDto[]>([]);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [isLoading, setIsLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [busyRegId, setBusyRegId] = useState<number | null>(null);

  const loadParticipants = useCallback(async () => {
    if (!selectedEventId) {
      setParticipants([]);
      return;
    }
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await organizerService.getParticipants(selectedEventId, {
        search: search.trim() || undefined,
        status: statusFilter,
      });
      setParticipants(res.participants ?? []);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, [search, selectedEventId, statusFilter]);

  useEffect(() => {
    void loadParticipants();
  }, [loadParticipants]);

  const handleCancel = async (regId: number) => {
    if (!selectedEventId) return;
    setBusyRegId(regId);
    setErrorMsg(null);
    try {
      await organizerService.cancelRegistration(
        selectedEventId,
        regId,
        'Cancelled by event organizer',
      );
      await loadParticipants();
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setBusyRegId(null);
    }
  };

  const columns: DataTableColumn<OrganizerParticipantDto>[] = [
    {
      key: 'registration_reference',
      header: 'Reg ID',
      render: (row) => (
        <span className="font-mono text-xs font-semibold text-ink-primary">
          {row.registration_reference}
        </span>
      ),
    },
    {
      key: 'participant_name',
      header: 'Participant',
      sortValue: (row) => row.participant_name,
      render: (row) => (
        <div>
          <div className="font-semibold text-ink-primary">{row.participant_name}</div>
          <div className="text-xs text-ink-muted">{row.participant_location || '—'}</div>
        </div>
      ),
    },
    {
      key: 'category_name',
      header: 'Category',
      render: (row) => <KinetraBadge size="sm">{row.category_name}</KinetraBadge>,
    },
    {
      key: 'registered_at',
      header: 'Registered',
      render: (row) => formatDateShort(row.registered_at),
    },
    {
      key: 'registration_status',
      header: 'Status',
      render: (row) => (
        <KinetraBadge
          size="sm"
          tone={
            row.registration_status === 'registered'
              ? 'success'
              : row.registration_status === 'cancelled'
                ? 'danger'
                : 'neutral'
          }
        >
          {row.registration_status}
        </KinetraBadge>
      ),
    },
    {
      key: 'payment_status',
      header: 'Payment',
      render: (row) => (
        <span className="text-xs capitalize text-ink-gray">
          {row.payment_status.replace('_', ' ')}
        </span>
      ),
    },
    {
      key: 'bib_number',
      header: 'Bib',
      render: (row) => (
        <span className="font-mono text-xs font-bold text-ink-primary">
          {row.bib_number ?? 'Unassigned'}
        </span>
      ),
    },
    {
      key: 'checked_in',
      header: 'Check-in',
      render: (row) => (
        <KinetraBadge size="sm" tone={row.checked_in ? 'success' : 'neutral'}>
          {row.checked_in ? 'Checked In' : 'Pending'}
        </KinetraBadge>
      ),
    },
    {
      key: 'actions',
      header: 'Action',
      render: (row) =>
        row.registration_status === 'registered' ? (
          <KinetraButton
            size="sm"
            variant="outline"
            loading={busyRegId === row.registration_id}
            leftIcon={<XCircle size={12} />}
            onClick={() => void handleCancel(row.registration_id)}
          >
            Cancel
          </KinetraButton>
        ) : (
          <span className="text-xs text-ink-muted">—</span>
        ),
    },
  ];

  return (
    <div className="space-y-4">
      <KinetraCard padding="md">
        <div className="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
          <div className="grid gap-3 sm:grid-cols-3 flex-1">
            <div>
              <label className="mb-1 block text-xs font-semibold text-ink-gray">
                Select Event
              </label>
              <select
                className="k-input w-full"
                value={selectedEventId ?? ''}
                onChange={(e) => onSelectEventId(Number(e.target.value))}
              >
                <option value="">Choose an event...</option>
                {events.map((ev) => (
                  <option key={ev.id} value={ev.id}>
                    {ev.title} ({ev.registration_count})
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-ink-gray">
                Registration Status
              </label>
              <select
                className="k-input w-full"
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
              >
                <option value="all">All Statuses</option>
                <option value="registered">Registered</option>
                <option value="cancelled">Cancelled</option>
                <option value="completed">Completed</option>
              </select>
            </div>
            <KinetraInput
              label="Search Participant / Bib / ID"
              placeholder="Name, KTR-1001, bib..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              leadingIcon={<Search size={14} />}
            />
          </div>

          {selectedEventId ? (
            <a
              href={organizerService.getParticipantsCsvUrl(selectedEventId)}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1.5 rounded-lg border border-border-subtle px-3 py-2 text-xs font-semibold text-ink-primary hover:bg-white/5 shrink-0"
            >
              <Download size={14} />
              <span>Export CSV</span>
            </a>
          ) : null}
        </div>
      </KinetraCard>

      {errorMsg ? <KinetraBanner tone="error">{errorMsg}</KinetraBanner> : null}

      <DataTable
        columns={columns}
        data={participants}
        rowKey={(row) => row.registration_id}
        isLoading={isLoading}
        emptyTitle={selectedEventId ? 'No participants yet' : 'Select an event'}
        emptyDescription={
          selectedEventId
            ? 'Genuine athlete registrations for this event will appear here automatically.'
            : 'Choose one of your events above to view registered participants.'
        }
      />
    </div>
  );
}
