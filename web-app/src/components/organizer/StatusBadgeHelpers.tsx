import { KinetraBadge } from '../ui';

export function getVerificationTone(
  status?: string | null,
): 'neutral' | 'brand' | 'success' | 'warning' | 'danger' {
  switch (status) {
    case 'verified':
      return 'success';
    case 'pending_admin_review':
    case 'under_review':
    case 'email_verification_pending':
    case 'more_info_required':
      return 'warning';
    case 'rejected':
    case 'suspended':
      return 'danger';
    default:
      return 'neutral';
  }
}

export function formatStatusLabel(status?: string | null): string {
  if (!status) return 'Not Submitted';
  return status
    .split('_')
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
    .join(' ');
}

export function getEventApprovalTone(
  status?: string | null,
): 'neutral' | 'brand' | 'success' | 'warning' | 'danger' {
  switch (status) {
    case 'published':
    case 'registration_open':
    case 'approved':
    case 'completed':
      return 'success';
    case 'submitted':
    case 'pending_approval':
    case 'more_info_required':
      return 'warning';
    case 'rejected':
    case 'cancelled':
    case 'suspended':
      return 'danger';
    default:
      return 'neutral';
  }
}

export function EventApprovalBadge({ status }: { status?: string | null }) {
  return (
    <KinetraBadge size="sm" tone={getEventApprovalTone(status)}>
      {formatStatusLabel(status || 'draft')}
    </KinetraBadge>
  );
}
