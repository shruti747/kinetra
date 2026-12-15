import { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, QrCode, Search, UserCheck, Users } from 'lucide-react';
import {
  DataTable,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
  MetricCard,
  type DataTableColumn,
} from '../ui';
import { normalizeAxiosError, organizerService } from '../../services';
import type {
  CheckInParticipantDto,
  OrganizerEventDto,
} from '../../services/organizerService';
import { formatDateShort } from '../../utils/formatters';

interface Props {
  events: OrganizerEventDto[];
  selectedEventId: number | null;
  onSelectEventId: (id: number) => void;
}

export function EventCheckInSection({
  events,
  selectedEventId,
  onSelectEventId,
}: Props) {
  const [summary, setSummary] = useState({
    total_registered: 0,
    checked_in: 0,
    not_checked_in: 0,
  });
  const [participants, setParticipants] = useState<CheckInParticipantDto[]>([]);
  const [lookupInput, setLookupInput] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; text: string } | null>(
    null,
  );

  const loadCheckIns = useCallback(async () => {
    if (!selectedEventId) {
      setParticipants([]);
      setSummary({ total_registered: 0, checked_in: 0, not_checked_in: 0 });
      return;
    }
    setIsLoading(true);
    try {
      const res = await organizerService.getCheckIns(selectedEventId);
      setSummary(res.summary);
      setParticipants(res.participants ?? []);
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setIsLoading(false);
    }
  }, [selectedEventId]);

  useEffect(() => {
    void loadCheckIns();
  }, [loadCheckIns]);

  const handleCheckInLookup = async () => {
    if (!selectedEventId || !lookupInput.trim()) return;
    setFeedback(null);
    try {
      const res = await organizerService.checkInParticipant({
        event_id: selectedEventId,
        lookup: lookupInput.trim(),
        method: lookupInput.trim().toUpperCase().startsWith('KTR-') ? 'qr' : 'bib_number',
      });
      setLookupInput('');
      setFeedback({ tone: 'success', text: res.message || 'Checked in!' });
      await loadCheckIns();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    }
  };

  const handleRowCheckIn = async (registrationId: number) => {
    if (!selectedEventId) return;
    setBusyId(registrationId);
    setFeedback(null);
    try {
      const res = await organizerService.checkInParticipant({
        event_id: selectedEventId,
        registration_id: registrationId,
        method: 'search',
      });
      setFeedback({ tone: 'success', text: res.message || 'Checked in!' });
      await loadCheckIns();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setBusyId(null);
    }
  };

  const filtered = participants.filter((p) => {
    const q = lookupInput.trim().toLowerCase();
    if (!q) return true;
    return (
      p.participant_name.toLowerCase().includes(q) ||
      p.registration_reference.toLowerCase().includes(q) ||
      (p.bib_number ?? '').toLowerCase().includes(q)
    );
  });

  const columns: DataTableColumn<CheckInParticipantDto>[] = [
    {
      key: 'registration_reference',
      header: 'Reg ID',
      render: (row) => <span className="font-mono text-xs">{row.registration_reference}</span>,
    },
    {
      key: 'participant_name',
      header: 'Participant',
      render: (row) => (
        <div>
          <div className="font-semibold text-ink-primary">{row.participant_name}</div>
          <div className="text-xs text-ink-muted">{row.category_name}</div>
        </div>
      ),
    },
    {
      key: 'bib_number',
      header: 'Bib',
      render: (row) => (
        <span className="font-mono text-xs font-bold">{row.bib_number ?? '—'}</span>
      ),
    },
    {
      key: 'checked_in',
      header: 'Status',
      render: (row) =>
        row.checked_in ? (
          <div>
            <KinetraBadge size="sm" tone="success">Checked In</KinetraBadge>
            {row.checked_in_at ? (
              <div className="mt-0.5 text-[11px] text-ink-muted">
                {formatDateShort(row.checked_in_at)}
              </div>
            ) : null}
          </div>
        ) : (
          <KinetraBadge size="sm" tone="neutral">Not Checked In</KinetraBadge>
        ),
    },
    {
      key: 'action',
      header: 'Action',
      render: (row) =>
        row.checked_in ? (
          <span className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-400">
            <CheckCircle2 size={14} /> Verified
          </span>
        ) : (
          <KinetraButton
            size="sm"
            loading={busyId === row.registration_id}
            leftIcon={<UserCheck size={12} />}
            onClick={() => void handleRowCheckIn(row.registration_id)}
          >
            Check In
          </KinetraButton>
        ),
    },
  ];

  return (
    <div className="space-y-4">
      <div className="grid gap-4 sm:grid-cols-3">
        <MetricCard label="Total Registered" value={summary.total_registered} icon={<Users size={16} />} />
        <MetricCard label="Checked In" value={summary.checked_in} icon={<CheckCircle2 size={16} />} />
        <MetricCard label="Pending Check-In" value={summary.not_checked_in} icon={<UserCheck size={16} />} />
      </div>

      <KinetraCard padding="md">
        <div className="flex flex-col gap-3 lg:flex-row lg:items-end">
          <div className="w-full lg:w-64">
            <label className="mb-1 block text-xs font-semibold text-ink-gray">Event</label>
            <select
              className="k-input w-full"
              value={selectedEventId ?? ''}
              onChange={(e) => onSelectEventId(Number(e.target.value))}
            >
              <option value="">Choose an event...</option>
              {events.map((ev) => (
                <option key={ev.id} value={ev.id}>{ev.title}</option>
              ))}
            </select>
          </div>
          <div className="flex-1">
            <KinetraInput
              label="Search Name / Bib Number / QR Reference (e.g. KTR-1001)"
              placeholder="Scan QR code, enter KTR-1001, bib, or name..."
              value={lookupInput}
              onChange={(e) => setLookupInput(e.target.value)}
              leadingIcon={<Search size={14} />}
            />
          </div>
          <KinetraButton
            disabled={!selectedEventId || !lookupInput.trim()}
            leftIcon={<QrCode size={14} />}
            onClick={() => void handleCheckInLookup()}
          >
            Quick Check-In
          </KinetraButton>
        </div>
      </KinetraCard>

      {feedback ? <KinetraBanner tone={feedback.tone}>{feedback.text}</KinetraBanner> : null}

      <DataTable
        columns={columns}
        data={filtered}
        rowKey={(row) => row.registration_id}
        isLoading={isLoading}
        emptyTitle="No participants to check in"
        emptyDescription="Select an event with confirmed registrations to manage race-day check-in."
      />
    </div>
  );
}
