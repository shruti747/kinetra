import { apiClient } from './apiClient';
import { envConfig } from '../utils/env';
import type { BaseApiResponse } from '../types/api';

function buildApiUrl(path: string): string {
  const base = envConfig.apiBaseUrl.replace(/\/+$/, '');
  const clean = path.replace(/^\/+/, '');
  return `${base}/${clean}`;
}

export interface PaymentIntegrationStatus {
  configured: boolean;
  provider: string | null;
  message: string;
}

export interface OrganizerProfileDto {
  id: number;
  user_id: number;
  organization_name: string;
  organization_type: string;
  contact_name: string;
  official_email: string;
  contact_phone: string;
  country: string;
  state: string;
  city: string;
  organization_address: string;
  website_url: string | null;
  registration_number: string | null;
  description: string;
  email_verified: number | boolean;
  email_verified_at: string | null;
  verification_status:
    | 'not_submitted'
    | 'email_verification_pending'
    | 'pending_admin_review'
    | 'under_review'
    | 'more_info_required'
    | 'verified'
    | 'rejected'
    | 'suspended';
  rejection_reason: string | null;
  admin_notes: string | null;
  reviewed_at: string | null;
  created_at: string;
}

export interface OrganizerDocumentDto {
  id: number;
  document_type: string;
  original_filename: string;
  mime_type: string;
  file_size: number;
  event_id?: number | null;
  created_at: string;
}

export interface OrganizerHistoryDto {
  id: number;
  action: string;
  previous_status: string | null;
  new_status: string;
  reason: string | null;
  actor_name?: string | null;
  created_at: string;
}

export interface OrganizerProfileResponse extends BaseApiResponse {
  platform_role: 'athlete' | 'platform_admin';
  profile: OrganizerProfileDto | null;
  history: OrganizerHistoryDto[];
  documents: OrganizerDocumentDto[];
  smtp_configured: boolean;
  payment_integration: PaymentIntegrationStatus;
}

export interface OrganizerEventDto {
  id: number;
  organizer_id: number | null;
  title: string;
  sport: string;
  event_type: string | null;
  status: string;
  approval_status: string;
  description: string | null;
  cover_image: string | null;
  event_date: string;
  event_time: string | null;
  start_time: string | null;
  end_time: string | null;
  registration_open_date: string | null;
  registration_close_date: string | null;
  venue: string;
  venue_address: string | null;
  locality: string | null;
  state: string | null;
  city: string | null;
  postal_code: string | null;
  latitude: number | null;
  longitude: number | null;
  venue_instructions: string | null;
  distance_km: number | null;
  max_capacity: number | null;
  available_capacity: number | null;
  min_age: number | null;
  max_age: number | null;
  requirements: string | null;
  categories: string[];
  entry_fee: number;
  is_paid: boolean;
  refund_policy: string | null;
  contact_email: string | null;
  contact_phone: string | null;
  rejection_reason: string | null;
  registration_count: number;
  checked_in_count: number;
  created_at: string;
}

export interface OrganizerParticipantDto {
  registration_id: number;
  registration_reference: string;
  participant_name: string;
  participant_location: string | null;
  preferred_sports: string | null;
  category_name: string;
  registration_status: string;
  payment_status: string;
  bib_number: string | null;
  checked_in: boolean;
  checked_in_at: string | null;
  checkin_method: string | null;
  checked_in_by_name: string | null;
  registered_at: string;
  cancelled_at: string | null;
  cancellation_reason: string | null;
}

export interface BibAssignmentDto {
  registration_id: number;
  registration_reference: string;
  participant_name: string;
  category_name: string;
  bib_number: string | null;
  assigned_at: string | null;
}

export interface CheckInParticipantDto {
  registration_id: number;
  registration_reference: string;
  participant_name: string;
  category_name: string;
  bib_number: string | null;
  checked_in: boolean;
  checked_in_at: string | null;
  checkin_method: string | null;
  checked_in_by_name: string | null;
}

export interface OrganizerAnalyticsResponse extends BaseApiResponse {
  summary: {
    total_events: number;
    published_events: number;
    pending_approvals: number;
    total_registrations: number;
    confirmed_registrations: number;
    cancelled_registrations: number;
    checked_in_participants: number;
  };
  registration_trends: { date: string; registrations: number }[];
  category_distribution: { sport: string; registrations: number }[];
  event_comparison: {
    event_id: number;
    title: string;
    sport: string;
    event_date: string;
    approval_status: string;
    confirmed_registrations: number;
    cancelled_registrations: number;
    checked_in_count: number;
    max_capacity: number | null;
  }[];
  payment_integration: PaymentIntegrationStatus;
}

export interface AdminApplicationDto extends OrganizerProfileDto {
  account_name: string;
  account_email: string;
  document_count: number;
  documents: OrganizerDocumentDto[];
  history: OrganizerHistoryDto[];
}

export interface AdminQueueResponse extends BaseApiResponse {
  organizer_applications: AdminApplicationDto[];
  event_queue: (OrganizerEventDto & { organizer_name?: string; organization_name?: string })[];
  audit_logs: {
    id: number;
    actor_user_id: number;
    actor_name?: string | null;
    actor_role: string;
    target_type: string;
    target_id: number | null;
    action: string;
    details_json: string | null;
    created_at: string;
  }[];
}

export const organizerService = {
  async getProfile() {
    const res = await apiClient.get<OrganizerProfileResponse>('organizer_profile.php');
    return res.data;
  },

  async saveProfile(payload: Partial<OrganizerProfileDto>) {
    const res = await apiClient.post<BaseApiResponse & { profile: OrganizerProfileDto }>(
      'organizer_profile.php',
      payload,
    );
    return res.data;
  },

  async sendEmailCode() {
    const res = await apiClient.post<BaseApiResponse & { smtp_configured?: boolean; code?: string }>(
      'organizer_email_verify.php',
      { action: 'send_code' },
    );
    return res.data;
  },

  async verifyEmailCode(code: string) {
    const res = await apiClient.post<BaseApiResponse & { profile: OrganizerProfileDto }>(
      'organizer_email_verify.php',
      { action: 'verify_code', code },
    );
    return res.data;
  },

  async uploadDocument(file: File, documentType: string, eventId?: number | null) {
    const formData = new FormData();
    formData.append('document', file);
    formData.append('document_type', documentType);
    if (eventId) formData.append('event_id', String(eventId));
    const res = await apiClient.post<BaseApiResponse & { document: OrganizerDocumentDto }>(
      'organizer_documents.php',
      formData,
      { headers: { 'Content-Type': 'multipart/form-data' } },
    );
    return res.data;
  },

  getDocumentUrl(documentId: number): string {
    return buildApiUrl(`organizer_documents.php?document_id=${documentId}`);
  },

  async getEvents(params?: { status?: string; search?: string }) {
    const res = await apiClient.get<
      BaseApiResponse & { verification_status: string; events: OrganizerEventDto[] }
    >('organizer_events.php', { params });
    return res.data;
  },

  async saveEvent(payload: Record<string, unknown>) {
    const res = await apiClient.post<
      BaseApiResponse & { event_id?: number; approval_status?: string }
    >('organizer_events.php', payload);
    return res.data;
  },

  async getParticipants(eventId: number, params?: { search?: string; status?: string; category?: string }) {
    const res = await apiClient.get<
      BaseApiResponse & {
        event: { id: number; title: string; max_capacity: number | null; approval_status: string };
        participants: OrganizerParticipantDto[];
        payment_integration: PaymentIntegrationStatus;
      }
    >('organizer_participants.php', { params: { event_id: eventId, ...params } });
    return res.data;
  },

  async cancelRegistration(eventId: number, registrationId: number, reason: string) {
    const res = await apiClient.post<BaseApiResponse>('organizer_participants.php', {
      action: 'cancel_registration',
      event_id: eventId,
      registration_id: registrationId,
      reason,
    });
    return res.data;
  },

  getParticipantsCsvUrl(eventId: number): string {
    return buildApiUrl(`organizer_participants.php?event_id=${eventId}&format=csv`);
  },

  async getBibs(eventId: number) {
    const res = await apiClient.get<
      BaseApiResponse & {
        assigned: BibAssignmentDto[];
        unassigned: BibAssignmentDto[];
        total_registered: number;
      }
    >('organizer_bibs.php', { params: { event_id: eventId } });
    return res.data;
  },

  async assignBib(eventId: number, registrationId: number, bibNumber: string) {
    const res = await apiClient.post<BaseApiResponse>('organizer_bibs.php', {
      action: 'assign',
      event_id: eventId,
      registration_id: registrationId,
      bib_number: bibNumber,
    });
    return res.data;
  },

  async removeBib(eventId: number, registrationId: number) {
    const res = await apiClient.post<BaseApiResponse>('organizer_bibs.php', {
      action: 'remove',
      event_id: eventId,
      registration_id: registrationId,
    });
    return res.data;
  },

  async bulkAssignBibs(eventId: number, prefix: string, startNumber: number) {
    const res = await apiClient.post<BaseApiResponse & { assigned_count?: number }>(
      'organizer_bibs.php',
      {
        action: 'bulk_assign',
        event_id: eventId,
        prefix,
        start_number: startNumber,
      },
    );
    return res.data;
  },

  getBibsCsvUrl(eventId: number): string {
    return buildApiUrl(`organizer_bibs.php?event_id=${eventId}&format=csv`);
  },

  async getCheckIns(eventId: number) {
    const res = await apiClient.get<
      BaseApiResponse & {
        summary: { total_registered: number; checked_in: number; not_checked_in: number };
        participants: CheckInParticipantDto[];
      }
    >('organizer_checkin.php', { params: { event_id: eventId } });
    return res.data;
  },

  async checkInParticipant(payload: {
    event_id: number;
    registration_id?: number;
    lookup?: string;
    method?: 'search' | 'registration_id' | 'bib_number' | 'qr';
  }) {
    const res = await apiClient.post<BaseApiResponse>('organizer_checkin.php', payload);
    return res.data;
  },

  async getAnalytics(params?: { event_id?: number; sport?: string; from_date?: string; to_date?: string }) {
    const res = await apiClient.get<OrganizerAnalyticsResponse>('organizer_analytics.php', {
      params,
    });
    return res.data;
  },

  async getAdminQueue() {
    const res = await apiClient.get<AdminQueueResponse>('admin_organizer_queue.php');
    return res.data;
  },

  async reviewOrganizerApplication(
    organizerProfileId: number,
    decision: 'approve' | 'reject' | 'request_info' | 'under_review' | 'suspend',
    reason?: string,
  ) {
    const res = await apiClient.post<BaseApiResponse>('admin_organizer_queue.php', {
      target_type: 'organizer',
      organizer_profile_id: organizerProfileId,
      decision,
      reason,
    });
    return res.data;
  },

  async reviewEventSubmission(
    eventId: number,
    decision: 'approve' | 'reject' | 'request_info' | 'suspend',
    reason?: string,
  ) {
    const res = await apiClient.post<BaseApiResponse>('admin_organizer_queue.php', {
      target_type: 'event',
      event_id: eventId,
      decision,
      reason,
    });
    return res.data;
  },
};
