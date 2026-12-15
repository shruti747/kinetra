import { useMemo, useState, type FormEvent } from 'react';
import { CalendarPlus } from 'lucide-react';
import {
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
} from '../ui';
import { normalizeAxiosError, organizerService } from '../../services';
import type { OrganizerEventDto } from '../../services/organizerService';
import { INDIAN_STATES, INDIAN_STATES_AND_CITIES } from '../../utils/indianLocations';

const SPORT_CATEGORIES = [
  'Running',
  'Walking',
  'Cycling',
  'Marathon',
  'Swimming',
  'Triathlon',
  'Fitness Competition',
  'College Sports',
  'Other',
];

interface Props {
  isVerifiedOrganizer: boolean;
  editingEvent?: OrganizerEventDto | null;
  onSaved: () => Promise<void>;
  onCancelEdit?: () => void;
}

export function EventCreationForm({
  isVerifiedOrganizer,
  editingEvent,
  onSaved,
  onCancelEdit,
}: Props) {
  const [title, setTitle] = useState(editingEvent?.title ?? '');
  const [sport, setSport] = useState(editingEvent?.sport ?? 'Running');
  const [eventType, setEventType] = useState(editingEvent?.event_type ?? 'Road Race');
  const [description, setDescription] = useState(editingEvent?.description ?? '');
  const [coverImage, setCoverImage] = useState(editingEvent?.cover_image ?? '');
  const [eventDate, setEventDate] = useState(editingEvent?.event_date ?? '');
  const [startTime, setStartTime] = useState(editingEvent?.start_time ?? '06:00');
  const [endTime, setEndTime] = useState(editingEvent?.end_time ?? '10:00');
  const [regOpenDate, setRegOpenDate] = useState(editingEvent?.registration_open_date ?? '');
  const [regCloseDate, setRegCloseDate] = useState(editingEvent?.registration_close_date ?? '');
  const [venue, setVenue] = useState(editingEvent?.venue ?? '');
  const [venueAddress, setVenueAddress] = useState(editingEvent?.venue_address ?? '');
  const [stateVal, setStateVal] = useState(editingEvent?.state ?? '');
  const [cityVal, setCityVal] = useState(editingEvent?.city ?? '');
  const [postalCode, setPostalCode] = useState(editingEvent?.postal_code ?? '');
  const [venueInstructions, setVenueInstructions] = useState(
    editingEvent?.venue_instructions ?? '',
  );
  const [distanceKm, setDistanceKm] = useState(
    editingEvent?.distance_km != null ? String(editingEvent.distance_km) : '10',
  );
  const [maxCapacity, setMaxCapacity] = useState(
    editingEvent?.max_capacity != null ? String(editingEvent.max_capacity) : '250',
  );
  const [minAge, setMinAge] = useState(
    editingEvent?.min_age != null ? String(editingEvent.min_age) : '',
  );
  const [maxAge, setMaxAge] = useState(
    editingEvent?.max_age != null ? String(editingEvent.max_age) : '',
  );
  const [categoriesText, setCategoriesText] = useState(
    editingEvent?.categories?.join(', ') || '5K Fun Run, 10K Timed',
  );
  const [requirements, setRequirements] = useState(editingEvent?.requirements ?? '');
  const [isPaid, setIsPaid] = useState(Boolean(editingEvent?.is_paid));
  const [entryFee, setEntryFee] = useState(
    editingEvent?.entry_fee != null ? String(editingEvent.entry_fee) : '0',
  );
  const [refundPolicy, setRefundPolicy] = useState(editingEvent?.refund_policy ?? '');
  const [contactEmail, setContactEmail] = useState(editingEvent?.contact_email ?? '');
  const [contactPhone, setContactPhone] = useState(editingEvent?.contact_phone ?? '');

  const [isSubmitting, setIsSubmitting] = useState(false);
  const [feedback, setFeedback] = useState<{ tone: 'success' | 'error'; text: string } | null>(
    null,
  );

  const cityOptions = useMemo(() => {
    if (!stateVal || !INDIAN_STATES_AND_CITIES[stateVal]) return [];
    return INDIAN_STATES_AND_CITIES[stateVal];
  }, [stateVal]);

  const submitForm = async (action: 'save_draft' | 'submit_review') => {
    setFeedback(null);
    if (!stateVal || !cityVal) {
      setFeedback({ tone: 'error', text: 'Please select both State and City for the event venue.' });
      return;
    }
    setIsSubmitting(true);
    try {
      const categories = categoriesText
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
      const res = await organizerService.saveEvent({
        action,
        event_id: editingEvent?.id ?? null,
        title,
        sport,
        event_type: eventType,
        description,
        cover_image: coverImage,
        event_date: eventDate,
        start_time: startTime,
        end_time: endTime,
        registration_open_date: regOpenDate,
        registration_close_date: regCloseDate,
        venue,
        venue_address: venueAddress,
        state: stateVal,
        city: cityVal,
        postal_code: postalCode,
        venue_instructions: venueInstructions,
        distance_km: distanceKm ? Number(distanceKm) : null,
        max_capacity: maxCapacity ? Number(maxCapacity) : null,
        min_age: minAge ? Number(minAge) : null,
        max_age: maxAge ? Number(maxAge) : null,
        requirements,
        categories,
        is_paid: isPaid,
        entry_fee: isPaid ? Number(entryFee || 0) : 0,
        refund_policy: refundPolicy,
        contact_email: contactEmail,
        contact_phone: contactPhone,
      });
      setFeedback({ tone: 'success', text: res.message || 'Event saved.' });
      await onSaved();
    } catch (err) {
      setFeedback({ tone: 'error', text: normalizeAxiosError(err).message });
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    void submitForm('submit_review');
  };

  if (!isVerifiedOrganizer) {
    return (
      <KinetraBanner tone="warning" title="Verified Organizer Required">
        Complete your Organizer Profile, verify your official email, and receive KINETRA Administrator verification before creating or submitting events.
      </KinetraBanner>
    );
  }

  return (
    <KinetraCard padding="lg">
      <div className="flex items-center justify-between mb-4">
        <div className="flex items-center gap-2">
          <CalendarPlus size={18} className="text-brand-primary" />
          <h3 className="text-lg font-bold text-ink-primary">
            {editingEvent ? `Edit Event: ${editingEvent.title}` : 'Create New Sports Event'}
          </h3>
        </div>
        {onCancelEdit ? (
          <KinetraButton variant="outline" size="sm" onClick={onCancelEdit}>
            Cancel Edit
          </KinetraButton>
        ) : null}
      </div>

      {feedback ? (
        <div className="mb-4">
          <KinetraBanner tone={feedback.tone}>{feedback.text}</KinetraBanner>
        </div>
      ) : null}

      <form onSubmit={handleSubmit} className="space-y-6">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <KinetraInput label="Event Name *" value={title} onChange={(e) => setTitle(e.target.value)} required />
          <div>
            <label className="mb-1.5 block text-xs font-semibold text-ink-gray">Sport Category *</label>
            <select className="k-input w-full" value={sport} onChange={(e) => setSport(e.target.value)}>
              {SPORT_CATEGORIES.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
          </div>
          <KinetraInput label="Event Type" placeholder="Road Race, Trail, Crit..." value={eventType} onChange={(e) => setEventType(e.target.value)} />
        </div>

        <div>
          <label className="mb-1.5 block text-xs font-semibold text-ink-gray">Event Description</label>
          <textarea className="k-input w-full min-h-[84px]" value={description} onChange={(e) => setDescription(e.target.value)} />
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
          <KinetraInput label="Event Date *" type="date" value={eventDate} onChange={(e) => setEventDate(e.target.value)} required />
          <KinetraInput label="Start Time" value={startTime} onChange={(e) => setStartTime(e.target.value)} />
          <KinetraInput label="End Time" value={endTime} onChange={(e) => setEndTime(e.target.value)} />
          <KinetraInput label="Registration Opens" type="date" value={regOpenDate} onChange={(e) => setRegOpenDate(e.target.value)} />
          <KinetraInput label="Registration Closes" type="date" value={regCloseDate} onChange={(e) => setRegCloseDate(e.target.value)} />
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <KinetraInput label="Venue Name *" value={venue} onChange={(e) => setVenue(e.target.value)} required />
          <div>
            <label className="mb-1.5 block text-xs font-semibold text-ink-gray">State *</label>
            <select
              className="k-input w-full"
              value={stateVal}
              onChange={(e) => { setStateVal(e.target.value); setCityVal(''); }}
              required
            >
              <option value="">Select State</option>
              {INDIAN_STATES.map((s) => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1.5 block text-xs font-semibold text-ink-gray">City *</label>
            <select
              className="k-input w-full"
              value={cityVal}
              onChange={(e) => setCityVal(e.target.value)}
              disabled={!stateVal}
              required
            >
              <option value="">{stateVal ? 'Select City' : 'Select State first'}</option>
              {cityOptions.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <KinetraInput label="Full Venue Address" value={venueAddress} onChange={(e) => setVenueAddress(e.target.value)} />
          <KinetraInput label="Postal Code" value={postalCode} onChange={(e) => setPostalCode(e.target.value)} />
          <KinetraInput label="Cover Image URL" placeholder="https://..." value={coverImage} onChange={(e) => setCoverImage(e.target.value)} />
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <KinetraInput label="Distance (km)" type="number" step="0.1" value={distanceKm} onChange={(e) => setDistanceKm(e.target.value)} />
          <KinetraInput label="Participant Capacity" type="number" value={maxCapacity} onChange={(e) => setMaxCapacity(e.target.value)} />
          <KinetraInput label="Min Age" type="number" value={minAge} onChange={(e) => setMinAge(e.target.value)} />
          <KinetraInput label="Max Age" type="number" value={maxAge} onChange={(e) => setMaxAge(e.target.value)} />
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <KinetraInput label="Event Categories (comma-separated)" value={categoriesText} onChange={(e) => setCategoriesText(e.target.value)} />
          <KinetraInput label="Venue Instructions" value={venueInstructions} onChange={(e) => setVenueInstructions(e.target.value)} />
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="flex items-center gap-2 pt-6">
            <input
              id="isPaidCheck"
              type="checkbox"
              checked={isPaid}
              onChange={(e) => setIsPaid(e.target.checked)}
            />
            <label htmlFor="isPaidCheck" className="text-sm text-ink-primary">
              Paid Registration
            </label>
          </div>
          {isPaid ? (
            <KinetraInput label="Registration Fee" type="number" step="0.01" value={entryFee} onChange={(e) => setEntryFee(e.target.value)} />
          ) : null}
          <KinetraInput label="Contact Email" type="email" value={contactEmail} onChange={(e) => setContactEmail(e.target.value)} />
          <KinetraInput label="Contact Phone" value={contactPhone} onChange={(e) => setContactPhone(e.target.value)} />
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <KinetraInput label="Participant Requirements" value={requirements} onChange={(e) => setRequirements(e.target.value)} />
          <KinetraInput label="Refund & Cancellation Policy" value={refundPolicy} onChange={(e) => setRefundPolicy(e.target.value)} />
        </div>

        <div className="flex flex-wrap justify-end gap-3">
          <KinetraButton
            type="button"
            variant="outline"
            loading={isSubmitting}
            onClick={() => void submitForm('save_draft')}
          >
            Save as Draft
          </KinetraButton>
          <KinetraButton type="submit" loading={isSubmitting}>
            Submit for Admin Approval
          </KinetraButton>
        </div>
      </form>
    </KinetraCard>
  );
}
