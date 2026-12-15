import { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, FileText, ShieldAlert, XCircle } from 'lucide-react';
import {
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
} from '../ui';
import { normalizeAxiosError, organizerService } from '../../services';
import type { AdminQueueResponse } from '../../services/organizerService';
import { formatDateShort } from '../../utils/formatters';
import {
  EventApprovalBadge,
  formatStatusLabel,
  getVerificationTone,
} from './StatusBadgeHelpers';

export function AdminApprovalQueueSection({ onUpdated }: { onUpdated: () => Promise<void> }) {
  const [queue, setQueue] = useState<AdminQueueResponse | null>(null);
  const [reasonByKey, setReasonByKey] = useState<Record<string, string>>({});
  const [isLoading, setIsLoading] = useState(true);
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; text: string } | null>(
    null,
  );

  const loadQueue = useCallback(async () => {
    setIsLoading(true);
    try {
      const res = await organizerService.getAdminQueue();
      setQueue(res);
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadQueue();
  }, [loadQueue]);

  const handleOrgDecision = async (
    profileId: number,
    decision: 'approve' | 'reject' | 'request_info' | 'suspend',
  ) => {
    setFeedback(null);
    try {
      const res = await organizerService.reviewOrganizerApplication(
        profileId,
        decision,
        reasonByKey[`org_${profileId}`]?.trim(),
      );
      setFeedback({ tone: 'success', text: res.message || 'Organizer updated.' });
      await loadQueue();
      await onUpdated();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    }
  };

  const handleEventDecision = async (
    eventId: number,
    decision: 'approve' | 'reject' | 'request_info' | 'suspend',
  ) => {
    setFeedback(null);
    try {
      const res = await organizerService.reviewEventSubmission(
        eventId,
        decision,
        reasonByKey[`ev_${eventId}`]?.trim(),
      );
      setFeedback({ tone: 'success', text: res.message || 'Event updated.' });
      await loadQueue();
      await onUpdated();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    }
  };

  if (isLoading) {
    return <KinetraCard padding="lg">Loading administrator review queue...</KinetraCard>;
  }

  return (
    <div className="space-y-6">
      {feedback ? <KinetraBanner tone={feedback.tone}>{feedback.text}</KinetraBanner> : null}

      <KinetraCard padding="lg">
        <div className="flex items-center gap-2 mb-4">
          <ShieldAlert size={18} className="text-brand-primary" />
          <h3 className="text-lg font-bold text-ink-primary">
            Organizer Verification Applications
          </h3>
        </div>

        {(queue?.organizer_applications ?? []).length === 0 ? (
          <p className="text-sm text-ink-muted">No organizer applications submitted yet.</p>
        ) : (
          <div className="space-y-4">
            {queue?.organizer_applications.map((app) => (
              <div
                key={app.id}
                className="rounded-xl border border-border-subtle p-4 space-y-3"
              >
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-ink-primary">{app.organization_name}</span>
                      <KinetraBadge size="sm" tone={getVerificationTone(app.verification_status)}>
                        {formatStatusLabel(app.verification_status)}
                      </KinetraBadge>
                      <KinetraBadge size="sm" tone={app.email_verified ? 'success' : 'warning'}>
                        {app.email_verified ? 'Email Verified' : 'Email Pending'}
                      </KinetraBadge>
                    </div>
                    <p className="mt-1 text-xs text-ink-gray">
                      {app.organization_type} • {app.contact_name} ({app.official_email}) • {app.city}, {app.state}
                    </p>
                    <p className="mt-1 text-xs text-ink-muted">{app.description}</p>
                  </div>

                  {app.documents?.length > 0 ? (
                    <div className="flex flex-wrap gap-2">
                      {app.documents.map((doc) => (
                        <a
                          key={doc.id}
                          href={organizerService.getDocumentUrl(doc.id)}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1 rounded-lg border border-border-subtle px-2.5 py-1 text-xs text-brand-primary hover:underline"
                        >
                          <FileText size={12} />
                          <span>{doc.original_filename}</span>
                        </a>
                      ))}
                    </div>
                  ) : null}
                </div>

                <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
                  <div className="flex-1">
                    <KinetraInput
                      label=""
                      placeholder="Review note / rejection reason..."
                      value={reasonByKey[`org_${app.id}`] ?? ''}
                      onChange={(e) =>
                        setReasonByKey((p) => ({ ...p, [`org_${app.id}`]: e.target.value }))
                      }
                    />
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <KinetraButton
                      size="sm"
                      leftIcon={<CheckCircle2 size={12} />}
                      onClick={() => void handleOrgDecision(app.id, 'approve')}
                    >
                      Approve
                    </KinetraButton>
                    <KinetraButton
                      size="sm"
                      variant="outline"
                      onClick={() => void handleOrgDecision(app.id, 'request_info')}
                    >
                      Request Info
                    </KinetraButton>
                    <KinetraButton
                      size="sm"
                      variant="outline"
                      leftIcon={<XCircle size={12} />}
                      onClick={() => void handleOrgDecision(app.id, 'reject')}
                    >
                      Reject
                    </KinetraButton>
                    <KinetraButton
                      size="sm"
                      variant="outline"
                      onClick={() => void handleOrgDecision(app.id, 'suspend')}
                    >
                      Suspend
                    </KinetraButton>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </KinetraCard>

      <KinetraCard padding="lg">
        <h3 className="mb-4 text-lg font-bold text-ink-primary">Event Approval &amp; Moderation Queue</h3>
        {(queue?.event_queue ?? []).length === 0 ? (
          <p className="text-sm text-ink-muted">No organizer events in review queue.</p>
        ) : (
          <div className="space-y-4">
            {queue?.event_queue.map((ev) => (
              <div key={ev.id} className="rounded-xl border border-border-subtle p-4 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-ink-primary">{ev.title}</span>
                      <EventApprovalBadge status={ev.approval_status} />
                    </div>
                    <p className="mt-1 text-xs text-ink-gray">
                      {ev.organization_name || ev.organizer_name} • {ev.sport} • {formatDateShort(ev.event_date)} • {ev.venue}
                    </p>
                  </div>
                </div>

                <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
                  <div className="flex-1">
                    <KinetraInput
                      label=""
                      placeholder="Approval note or rejection reason..."
                      value={reasonByKey[`ev_${ev.id}`] ?? ''}
                      onChange={(e) =>
                        setReasonByKey((p) => ({ ...p, [`ev_${ev.id}`]: e.target.value }))
                      }
                    />
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <KinetraButton size="sm" onClick={() => void handleEventDecision(ev.id, 'approve')}>
                      Approve
                    </KinetraButton>
                    <KinetraButton size="sm" variant="outline" onClick={() => void handleEventDecision(ev.id, 'request_info')}>
                      Request Info
                    </KinetraButton>
                    <KinetraButton size="sm" variant="outline" onClick={() => void handleEventDecision(ev.id, 'reject')}>
                      Reject
                    </KinetraButton>
                    <KinetraButton size="sm" variant="outline" onClick={() => void handleEventDecision(ev.id, 'suspend')}>
                      Suspend
                    </KinetraButton>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </KinetraCard>
    </div>
  );
}
