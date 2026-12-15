import { useMemo, useState, type FormEvent } from 'react';
import { CheckCircle2, FileText, Mail, ShieldCheck, Upload } from 'lucide-react';
import {
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
} from '../ui';
import { normalizeAxiosError, organizerService } from '../../services';
import type {
  OrganizerDocumentDto,
  OrganizerHistoryDto,
  OrganizerProfileDto,
} from '../../services/organizerService';
import { INDIAN_STATES, INDIAN_STATES_AND_CITIES } from '../../utils/indianLocations';
import { formatDateShort } from '../../utils/formatters';
import { formatStatusLabel, getVerificationTone } from './StatusBadgeHelpers';

const ORG_TYPES = [
  'Sports Organization',
  'Running Club',
  'Cycling Club',
  'Educational Institution',
  'College or University',
  'Fitness Organization',
  'Event Management Company',
  'Individual Event Organizer',
  'Other',
];

interface Props {
  profile: OrganizerProfileDto | null;
  documents: OrganizerDocumentDto[];
  history: OrganizerHistoryDto[];
  smtpConfigured: boolean;
  onUpdated: () => Promise<void>;
}

export function OrganizerVerificationSection({
  profile,
  documents,
  history,
  smtpConfigured,
  onUpdated,
}: Props) {
  const [organizationName, setOrganizationName] = useState(profile?.organization_name ?? '');
  const [organizationType, setOrganizationType] = useState(
    profile?.organization_type ?? 'Sports Organization',
  );
  const [contactName, setContactName] = useState(profile?.contact_name ?? '');
  const [officialEmail, setOfficialEmail] = useState(profile?.official_email ?? '');
  const [contactPhone, setContactPhone] = useState(profile?.contact_phone ?? '');
  const [country, setCountry] = useState(profile?.country ?? 'India');
  const [stateVal, setStateVal] = useState(profile?.state ?? '');
  const [cityVal, setCityVal] = useState(profile?.city ?? '');
  const [address, setAddress] = useState(profile?.organization_address ?? '');
  const [websiteUrl, setWebsiteUrl] = useState(profile?.website_url ?? '');
  const [regNumber, setRegNumber] = useState(profile?.registration_number ?? '');
  const [description, setDescription] = useState(profile?.description ?? '');

  const [otpCode, setOtpCode] = useState('');
  const [docType, setDocType] = useState('organization_proof');
  const [isSaving, setIsSaving] = useState(false);
  const [isSendingOtp, setIsSendingOtp] = useState(false);
  const [isVerifyingOtp, setIsVerifyingOtp] = useState(false);
  const [isUploading, setIsUploading] = useState(false);
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error' | 'warning'; text: string } | null>(null);

  const cityOptions = useMemo(() => {
    if (!stateVal || !INDIAN_STATES_AND_CITIES[stateVal]) return [];
    return INDIAN_STATES_AND_CITIES[stateVal];
  }, [stateVal]);

  const handleStateChange = (nextState: string) => {
    setStateVal(nextState);
    setCityVal('');
  };

  const handleSubmitApplication = async (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    if (!stateVal || !cityVal) {
      setFeedback({ tone: 'error', text: 'Please select both State and City.' });
      return;
    }
    setIsSaving(true);
    try {
      const res = await organizerService.saveProfile({
        organization_name: organizationName,
        organization_type: organizationType,
        contact_name: contactName,
        official_email: officialEmail,
        contact_phone: contactPhone,
        country,
        state: stateVal,
        city: cityVal,
        organization_address: address,
        website_url: websiteUrl || null,
        registration_number: regNumber || null,
        description,
      });
      setFeedback({ tone: 'success', text: res.message || 'Organizer application saved.' });
      await onUpdated();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setIsSaving(false);
    }
  };

  const handleSendCode = async () => {
    setFeedback(null);
    setIsSendingOtp(true);
    try {
      const res = await organizerService.sendEmailCode();
      setFeedback({ tone: 'success', text: res.message || 'Verification code sent.' });
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setIsSendingOtp(false);
    }
  };

  const handleVerifyCode = async () => {
    setFeedback(null);
    setIsVerifyingOtp(true);
    try {
      const res = await organizerService.verifyEmailCode(otpCode.trim());
      setOtpCode('');
      setFeedback({ tone: 'success', text: res.message || 'Email verified.' });
      await onUpdated();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setIsVerifyingOtp(false);
    }
  };

  const handleUploadDoc = async (file: File | undefined) => {
    if (!file) return;
    setFeedback(null);
    setIsUploading(true);
    try {
      const res = await organizerService.uploadDocument(file, docType);
      setFeedback({ tone: 'success', text: res.message || 'Document uploaded.' });
      await onUpdated();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setIsUploading(false);
    }
  };

  const status = profile?.verification_status ?? 'not_submitted';
  const isEmailVerified = Boolean(profile?.email_verified);

  return (
    <div className="space-y-6">
      <KinetraCard padding="lg">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <div className="flex items-center gap-2">
              <ShieldCheck size={18} className="text-brand-primary" />
              <h3 className="text-lg font-bold text-ink-primary">
                Organizer Profile &amp; Verification
              </h3>
              <KinetraBadge tone={getVerificationTone(status)}>
                {formatStatusLabel(status)}
              </KinetraBadge>
            </div>
            <p className="mt-1 text-sm text-ink-gray">
              Only KINETRA-verified organizers can submit and publish public sports events. Email verification confirms email ownership; final approval is granted by a Platform Administrator.
            </p>
          </div>
          {status === 'verified' ? (
            <div className="inline-flex items-center gap-1.5 rounded-full bg-emerald-500/15 px-3 py-1.5 text-xs font-bold text-emerald-400">
              <CheckCircle2 size={14} />
              <span>Verified Organizer</span>
            </div>
          ) : null}
        </div>
      </KinetraCard>

      {profile?.rejection_reason ? (
        <KinetraBanner tone="error" title="Administrator Review Note">
          {profile.rejection_reason}
        </KinetraBanner>
      ) : null}

      {feedback ? (
        <KinetraBanner tone={feedback.tone}>{feedback.text}</KinetraBanner>
      ) : null}

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="lg:col-span-7">
          <KinetraCard padding="lg">
            <h4 className="mb-4 text-base font-bold text-ink-primary">
              Organization Application
            </h4>
            <form onSubmit={handleSubmitApplication} className="space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <KinetraInput
                  label="Organization Name *"
                  value={organizationName}
                  onChange={(e) => setOrganizationName(e.target.value)}
                  required
                />
                <div>
                  <label className="mb-1.5 block text-xs font-semibold text-ink-gray">
                    Organization Type *
                  </label>
                  <select
                    className="k-input w-full"
                    value={organizationType}
                    onChange={(e) => setOrganizationType(e.target.value)}
                  >
                    {ORG_TYPES.map((t) => (
                      <option key={t} value={t}>
                        {t}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <KinetraInput
                  label="Contact Person Full Name *"
                  value={contactName}
                  onChange={(e) => setContactName(e.target.value)}
                  required
                />
                <KinetraInput
                  label="Official Email Address *"
                  type="email"
                  value={officialEmail}
                  onChange={(e) => setOfficialEmail(e.target.value)}
                  required
                />
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <KinetraInput
                  label="Contact Phone Number *"
                  value={contactPhone}
                  onChange={(e) => setContactPhone(e.target.value)}
                  required
                />
                <KinetraInput
                  label="Country *"
                  value={country}
                  onChange={(e) => setCountry(e.target.value)}
                  required
                />
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-xs font-semibold text-ink-gray">
                    State / Union Territory *
                  </label>
                  <select
                    className="k-input w-full"
                    value={stateVal}
                    onChange={(e) => handleStateChange(e.target.value)}
                    required
                  >
                    <option value="">Select State</option>
                    {INDIAN_STATES.map((st) => (
                      <option key={st} value={st}>
                        {st}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="mb-1.5 block text-xs font-semibold text-ink-gray">
                    City *
                  </label>
                  <select
                    className="k-input w-full"
                    value={cityVal}
                    onChange={(e) => setCityVal(e.target.value)}
                    disabled={!stateVal}
                    required
                  >
                    <option value="">
                      {stateVal ? 'Select City' : 'Select a State first'}
                    </option>
                    {cityOptions.map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <KinetraInput
                label="Organization Address *"
                value={address}
                onChange={(e) => setAddress(e.target.value)}
                required
              />

              <div className="grid gap-4 sm:grid-cols-2">
                <KinetraInput
                  label="Website or Official Social Page"
                  placeholder="https://..."
                  value={websiteUrl}
                  onChange={(e) => setWebsiteUrl(e.target.value)}
                />
                <KinetraInput
                  label="Registration / Incorporation Number"
                  value={regNumber}
                  onChange={(e) => setRegNumber(e.target.value)}
                />
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-semibold text-ink-gray">
                  Brief Description of Organization *
                </label>
                <textarea
                  className="k-input w-full min-h-[96px]"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  required
                />
              </div>

              <div className="flex justify-end">
                <KinetraButton type="submit" loading={isSaving}>
                  {profile ? 'Update Organizer Application' : 'Submit Organizer Application'}
                </KinetraButton>
              </div>
            </form>
          </KinetraCard>
        </div>

        <div className="lg:col-span-5 space-y-6">
          <KinetraCard padding="lg">
            <div className="flex items-center gap-2 mb-3">
              <Mail size={16} className="text-brand-primary" />
              <h4 className="text-base font-bold text-ink-primary">
                Official Email Verification
              </h4>
            </div>
            {!profile ? (
              <p className="text-sm text-ink-muted">
                Submit your organization application first to verify your official email address.
              </p>
            ) : isEmailVerified ? (
              <KinetraBanner tone="success" title="Email Ownership Verified">
                Verified for {profile.official_email}.
              </KinetraBanner>
            ) : (
              <div className="space-y-3">
                {!smtpConfigured ? (
                  <KinetraBanner tone="warning" title="SMTP Not Configured">
                    Outgoing email delivery requires configuring <code>SMTP_HOST</code>, <code>SMTP_PORT</code>, <code>SMTP_USER</code>, <code>SMTP_PASS</code>, and <code>SMTP_FROM_EMAIL</code> in <code>kinetra-backend/.env</code>.
                  </KinetraBanner>
                ) : null}
                <KinetraButton
                  variant="outline"
                  size="sm"
                  loading={isSendingOtp}
                  onClick={() => void handleSendCode()}
                >
                  Send 6-Digit Verification Code
                </KinetraButton>
                <div className="flex gap-2">
                  <KinetraInput
                    label=""
                    placeholder="Enter 6-digit code"
                    value={otpCode}
                    onChange={(e) => setOtpCode(e.target.value)}
                  />
                  <KinetraButton
                    size="sm"
                    loading={isVerifyingOtp}
                    onClick={() => void handleVerifyCode()}
                  >
                    Verify
                  </KinetraButton>
                </div>
              </div>
            )}
          </KinetraCard>

          <KinetraCard padding="lg">
            <div className="flex items-center gap-2 mb-3">
              <Upload size={16} className="text-brand-primary" />
              <h4 className="text-base font-bold text-ink-primary">
                Supporting Documents
              </h4>
            </div>
            {!profile ? (
              <p className="text-sm text-ink-muted">
                Save your organization profile before uploading verification documents.
              </p>
            ) : (
              <div className="space-y-3">
                <div className="flex flex-wrap items-center gap-2">
                  <select
                    className="k-input text-xs"
                    value={docType}
                    onChange={(e) => setDocType(e.target.value)}
                  >
                    <option value="organization_proof">Registration / Trust Deed</option>
                    <option value="authorization_letter">Authorization Letter</option>
                    <option value="identity_proof">Authorized Representative ID</option>
                  </select>
                  <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-border-subtle px-3 py-2 text-xs font-semibold text-ink-primary hover:bg-white/5">
                    <Upload size={14} />
                    <span>{isUploading ? 'Uploading...' : 'Upload PDF / Image'}</span>
                    <input
                      type="file"
                      className="hidden"
                      accept=".pdf,.jpg,.jpeg,.png,.webp"
                      disabled={isUploading}
                      onChange={(e) => void handleUploadDoc(e.target.files?.[0])}
                    />
                  </label>
                </div>

                {documents.length === 0 ? (
                  <p className="text-xs text-ink-muted">No supporting documents uploaded yet.</p>
                ) : (
                  <ul className="space-y-2">
                    {documents.map((doc) => (
                      <li
                        key={doc.id}
                        className="flex items-center justify-between rounded-lg border border-border-subtle px-3 py-2 text-xs"
                      >
                        <div className="flex items-center gap-2 min-w-0">
                          <FileText size={14} className="shrink-0 text-brand-primary" />
                          <span className="truncate font-medium text-ink-primary">
                            {doc.original_filename}
                          </span>
                        </div>
                        <a
                          href={organizerService.getDocumentUrl(doc.id)}
                          target="_blank"
                          rel="noreferrer"
                          className="text-brand-primary font-semibold hover:underline shrink-0 ml-2"
                        >
                          View
                        </a>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            )}
          </KinetraCard>

          <KinetraCard padding="lg">
            <h4 className="mb-3 text-base font-bold text-ink-primary">
              Verification History
            </h4>
            {history.length === 0 ? (
              <p className="text-xs text-ink-muted">No verification history yet.</p>
            ) : (
              <div className="space-y-2.5 max-h-60 overflow-y-auto">
                {history.map((h) => (
                  <div
                    key={h.id}
                    className="rounded-lg border border-border-subtle px-3 py-2 text-xs"
                  >
                    <div className="flex items-center justify-between">
                      <span className="font-semibold text-ink-primary">
                        {formatStatusLabel(h.new_status)}
                      </span>
                      <span className="text-ink-muted">
                        {formatDateShort(h.created_at)}
                      </span>
                    </div>
                    {h.reason ? (
                      <p className="mt-1 text-ink-gray">{h.reason}</p>
                    ) : null}
                  </div>
                ))}
              </div>
            )}
          </KinetraCard>
        </div>
      </div>
    </div>
  );
}
