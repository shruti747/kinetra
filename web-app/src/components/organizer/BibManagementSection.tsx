import { useCallback, useEffect, useState } from 'react';
import { Download, Hash, Trash2 } from 'lucide-react';
import {
  DataTable,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
  type DataTableColumn,
} from '../ui';
import { normalizeAxiosError, organizerService } from '../../services';
import type {
  BibAssignmentDto,
  OrganizerEventDto,
} from '../../services/organizerService';

interface Props {
  events: OrganizerEventDto[];
  selectedEventId: number | null;
  onSelectEventId: (id: number) => void;
}

export function BibManagementSection({
  events,
  selectedEventId,
  onSelectEventId,
}: Props) {
  const [assigned, setAssigned] = useState<BibAssignmentDto[]>([]);
  const [unassigned, setUnassigned] = useState<BibAssignmentDto[]>([]);
  const [bibInputs, setBibInputs] = useState<Record<number, string>>({});
  const [bulkPrefix, setBulkPrefix] = useState('K-');
  const [bulkStart, setBulkStart] = useState('101');
  const [isLoading, setIsLoading] = useState(false);
  const [isBulkBusy, setIsBulkBusy] = useState(false);
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; text: string } | null>(
    null,
  );

  const loadBibs = useCallback(async () => {
    if (!selectedEventId) {
      setAssigned([]);
      setUnassigned([]);
      return;
    }
    setIsLoading(true);
    try {
      const res = await organizerService.getBibs(selectedEventId);
      setAssigned(res.assigned ?? []);
      setUnassigned(res.unassigned ?? []);
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setIsLoading(false);
    }
  }, [selectedEventId]);

  useEffect(() => {
    void loadBibs();
  }, [loadBibs]);

  const handleAssign = async (registrationId: number) => {
    if (!selectedEventId) return;
    const bib = (bibInputs[registrationId] ?? '').trim();
    if (!bib) return;
    setFeedback(null);
    try {
      const res = await organizerService.assignBib(selectedEventId, registrationId, bib);
      setFeedback({ tone: 'success', text: res.message || 'Bib assigned.' });
      await loadBibs();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    }
  };

  const handleRemove = async (registrationId: number) => {
    if (!selectedEventId) return;
    setFeedback(null);
    try {
      const res = await organizerService.removeBib(selectedEventId, registrationId);
      setFeedback({ tone: 'success', text: res.message || 'Bib removed.' });
      await loadBibs();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    }
  };

  const handleBulkAssign = async () => {
    if (!selectedEventId) return;
    setFeedback(null);
    setIsBulkBusy(true);
    try {
      const res = await organizerService.bulkAssignBibs(
        selectedEventId,
        bulkPrefix.trim(),
        Number(bulkStart || 101),
      );
      setFeedback({ tone: 'success', text: res.message || 'Bulk assignment completed.' });
      await loadBibs();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setIsBulkBusy(false);
    }
  };

  const allRows = [...unassigned, ...assigned];
  const columns: DataTableColumn<BibAssignmentDto>[] = [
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
      header: 'Current Bib',
      render: (row) => (
        <span className="font-mono text-xs font-bold text-ink-primary">
          {row.bib_number ?? 'Unassigned'}
        </span>
      ),
    },
    {
      key: 'assign',
      header: 'Assign / Update Bib',
      render: (row) => (
        <div className="flex items-center gap-2">
          <input
            type="text"
            className="k-input w-28 text-xs"
            placeholder={row.bib_number ?? 'e.g. K-105'}
            value={bibInputs[row.registration_id] ?? ''}
            onChange={(e) =>
              setBibInputs((prev) => ({
                ...prev,
                [row.registration_id]: e.target.value,
              }))
            }
          />
          <KinetraButton size="sm" onClick={() => void handleAssign(row.registration_id)}>
            Save
          </KinetraButton>
          {row.bib_number ? (
            <KinetraButton
              size="sm"
              variant="outline"
              leftIcon={<Trash2 size={12} />}
              onClick={() => void handleRemove(row.registration_id)}
            >
              Remove
            </KinetraButton>
          ) : null}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-4">
      <KinetraCard padding="md">
        <div className="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
          <div className="grid gap-3 sm:grid-cols-3 flex-1">
            <div>
              <label className="mb-1 block text-xs font-semibold text-ink-gray">Event</label>
              <select
                className="k-input w-full"
                value={selectedEventId ?? ''}
                onChange={(e) => onSelectEventId(Number(e.target.value))}
              >
                <option value="">Choose an event...</option>
                {events.map((ev) => (
                  <option key={ev.id} value={ev.id}>
                    {ev.title}
                  </option>
                ))}
              </select>
            </div>
            <KinetraInput
              label="Bulk Prefix"
              value={bulkPrefix}
              onChange={(e) => setBulkPrefix(e.target.value)}
            />
            <KinetraInput
              label="Start Number"
              type="number"
              value={bulkStart}
              onChange={(e) => setBulkStart(e.target.value)}
            />
          </div>

          <div className="flex flex-wrap gap-2">
            <KinetraButton
              size="sm"
              loading={isBulkBusy}
              disabled={!selectedEventId || unassigned.length === 0}
              leftIcon={<Hash size={14} />}
              onClick={() => void handleBulkAssign()}
            >
              Bulk Assign ({unassigned.length})
            </KinetraButton>
            {selectedEventId ? (
              <a
                href={organizerService.getBibsCsvUrl(selectedEventId)}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1.5 rounded-lg border border-border-subtle px-3 py-2 text-xs font-semibold text-ink-primary hover:bg-white/5"
              >
                <Download size={14} />
                <span>Export Bibs</span>
              </a>
            ) : null}
          </div>
        </div>
      </KinetraCard>

      {feedback ? <KinetraBanner tone={feedback.tone}>{feedback.text}</KinetraBanner> : null}

      <DataTable
        columns={columns}
        data={allRows}
        rowKey={(row) => row.registration_id}
        isLoading={isLoading}
        emptyTitle="No active registrations for bib assignment"
        emptyDescription="Registered participants for the selected event will appear here."
      />
    </div>
  );
}
