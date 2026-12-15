import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Calendar,
  CheckCircle2,
  Flag,
  MapPin,
  RefreshCw,
  Search,
  Trophy,
} from 'lucide-react';
import {
  DataTable,
  EmptyState,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
  KinetraSelect,
  Skeleton,
  type DataTableColumn,
} from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { ROUTE_PATHS } from '../routes/routePaths';
import {
  activityService,
  communityService,
  normalizeAxiosError,
} from '../services';
import type { BackendActivityDto, EventDto } from '../types/api';
import { envConfig } from '../utils/env';
import {
  formatCurrencyGbp,
  formatDateShort,
  formatDistanceKm,
  formatDurationSeconds,
} from '../utils/formatters';

export function EventsPage() {
  useDocumentTitle(`Events & Races — ${envConfig.appName}`);
  const [events, setEvents] = useState<EventDto[]>([]);
  const [search, setSearch] = useState('');
  const [sportFilter, setSportFilter] = useState('All');
  const [onlyRegistered, setOnlyRegistered] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loadEvents = useCallback(async () => {
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await communityService.getEvents();
      setEvents(res.events ?? []);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadEvents();
  }, [loadEvents]);

  const sports = useMemo(
    () => ['All', ...Array.from(new Set(events.map((e) => e.sport).filter(Boolean)))],
    [events],
  );

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return events.filter((e) => {
      if (onlyRegistered && !e.is_registered) return false;
      if (sportFilter !== 'All' && e.sport !== sportFilter) return false;
      if (!q) return true;
      return (
        e.title.toLowerCase().includes(q) ||
        e.venue.toLowerCase().includes(q) ||
        e.sport.toLowerCase().includes(q)
      );
    });
  }, [events, onlyRegistered, search, sportFilter]);

  return (
    <div className="space-y-6">
      <KinetraCard padding="md">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="flex flex-wrap items-end gap-3 flex-1">
            <div className="w-60">
              <KinetraInput
                label="Search Events"
                placeholder="Event name or venue..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                leadingIcon={<Search size={14} />}
              />
            </div>
            <div className="w-40">
              <KinetraSelect
                label="Sport"
                value={sportFilter}
                onChange={(e) => setSportFilter(e.target.value)}
                options={sports.map((s) => ({ value: s, label: s }))}
              />
            </div>
            <KinetraButton
              size="sm"
              variant={onlyRegistered ? 'primary' : 'outline'}
              onClick={() => setOnlyRegistered((prev) => !prev)}
            >
              {onlyRegistered ? 'Showing Registered' : 'Registered Only'}
            </KinetraButton>
          </div>

          <div className="flex gap-2">
            <KinetraButton
              size="sm"
              variant="outline"
              leftIcon={<RefreshCw size={14} />}
              onClick={() => void loadEvents()}
            >
              Refresh
            </KinetraButton>
            <Link to={ROUTE_PATHS.RACE_LOG}>
              <KinetraButton size="sm" variant="secondary" leftIcon={<Flag size={14} />}>
                Race Log
              </KinetraButton>
            </Link>
          </div>
        </div>
      </KinetraCard>

      {errorMsg ? (
        <KinetraBanner
          tone="error"
          action={
            <KinetraButton size="sm" variant="outline" onClick={() => void loadEvents()}>
              Retry
            </KinetraButton>
          }
        >
          {errorMsg}
        </KinetraBanner>
      ) : null}

      {isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <Skeleton className="h-44 w-full" />
          <Skeleton className="h-44 w-full" />
          <Skeleton className="h-44 w-full" />
        </div>
      ) : filtered.length === 0 ? (
        <KinetraCard>
          <EmptyState
            icon={<Calendar size={20} />}
            title="No matching events"
            description="No published events in events_list.php matched your filter."
          />
        </KinetraCard>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {filtered.map((ev) => (
            <KinetraCard
              key={ev.id}
              padding="md"
              className="flex flex-col justify-between gap-4 transition-colors duration-150 hover:border-brand-primary/40"
            >
              <div>
                <div className="flex items-center justify-between gap-2">
                  <KinetraBadge tone="brand" size="sm">
                    {ev.sport}
                  </KinetraBadge>
                  <KinetraBadge
                    tone={ev.is_registered ? 'success' : 'neutral'}
                    size="sm"
                  >
                    {ev.is_registered
                      ? 'Registered'
                      : formatCurrencyGbp(Number(ev.entry_fee || 0))}
                  </KinetraBadge>
                </div>

                <h3 className="mt-2.5 text-base font-bold text-ink-primary">
                  {ev.title}
                </h3>
                <div className="mt-1 text-xs text-ink-gray flex items-center gap-1">
                  <Calendar size={12} /> {formatDateShort(ev.event_date)}
                </div>
                <div className="mt-0.5 text-xs text-ink-gray flex items-center gap-1">
                  <MapPin size={12} /> {ev.venue}
                </div>
                {ev.description ? (
                  <p className="mt-2 text-xs text-ink-secondary line-clamp-2">
                    {ev.description}
                  </p>
                ) : null}
              </div>

              <div className="flex flex-wrap gap-2 border-t border-surface-subtle pt-3">
                <Link to={`/events/${ev.id}`} className="flex-1">
                  <KinetraButton size="sm" fullWidth>
                    Event Details
                  </KinetraButton>
                </Link>
                {ev.linked_challenge_id ? (
                  <Link to={`/community/challenges/${ev.linked_challenge_id}`}>
                    <KinetraButton size="sm" variant="outline" leftIcon={<Trophy size={13} />}>
                      Challenge
                    </KinetraButton>
                  </Link>
                ) : null}
              </div>
            </KinetraCard>
          ))}
        </div>
      )}
    </div>
  );
}

export function RaceDayPage() {
  const { eventId } = useParams<{ eventId: string }>();
  const [event, setEvent] = useState<EventDto | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isRegistering, setIsRegistering] = useState(false);
  const [regMessage, setRegMessage] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useDocumentTitle(`${event?.title ?? 'Race Day'} — ${envConfig.appName}`);

  useEffect(() => {
    let active = true;
    setIsLoading(true);
    communityService
      .getEvents()
      .then((res) => {
        if (!active) return;
        const found =
          (res.events ?? []).find((e) => String(e.id) === eventId) ?? null;
        setEvent(found);
      })
      .catch((err) => {
        if (active) setErrorMsg(normalizeAxiosError(err).message);
      })
      .finally(() => {
        if (active) setIsLoading(false);
      });
    return () => {
      active = false;
    };
  }, [eventId]);

  if (isLoading) return <Skeleton className="h-56 w-full" />;
  if (errorMsg) return <KinetraBanner tone="error">{errorMsg}</KinetraBanner>;
  if (!event) {
    return (
      <KinetraCard>
        <EmptyState
          title="Event not found"
          action={
            <Link to={ROUTE_PATHS.EVENTS}>
              <KinetraButton size="sm">Back to Events</KinetraButton>
            </Link>
          }
        />
      </KinetraCard>
    );
  }

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <Link to={ROUTE_PATHS.EVENTS}>
        <KinetraButton variant="ghost" size="sm" leftIcon={<ArrowLeft size={14} />}>
          All Events
        </KinetraButton>
      </Link>

      <KinetraCard padding="lg" className="space-y-4">
        <div className="flex flex-wrap items-center gap-2">
          <KinetraBadge tone="brand">{event.sport}</KinetraBadge>
          <KinetraBadge
            tone={
              event.is_registered
                ? 'success'
                : event.status === 'cancelled'
                  ? 'danger'
                  : event.status === 'closed'
                    ? 'warning'
                    : 'neutral'
            }
          >
            {event.is_registered
              ? 'Registered'
              : event.status === 'cancelled'
                ? 'Cancelled'
                : event.status === 'closed'
                  ? 'Closed'
                  : 'Open'}
          </KinetraBadge>
        </div>

        <h2 className="text-2xl font-extrabold text-ink-primary">{event.title}</h2>
        <div className="text-xs text-ink-gray space-y-1">
          <div>Date: {formatDateShort(event.event_date)}</div>
          <div>Venue: {event.venue}</div>
          <div>
            Distance:{' '}
            {event.distance_km ? `${Number(event.distance_km).toFixed(1)} km` : '—'} · Entry Fee:{' '}
            {formatCurrencyGbp(Number(event.entry_fee || 0))}
          </div>
        </div>

        {event.description ? (
          <p className="text-sm text-ink-secondary leading-relaxed">
            {event.description}
          </p>
        ) : null}

        {regMessage ? <KinetraBanner tone="success">{regMessage}</KinetraBanner> : null}

        <div className="flex flex-wrap gap-2.5 pt-2">
          {!event.is_registered && (event.status ?? 'published') === 'published' ? (
            <KinetraButton
              loading={isRegistering}
              onClick={() => {
                setIsRegistering(true);
                setErrorMsg(null);
                communityService
                  .registerForEvent(event.id)
                  .then((res) => {
                    setEvent((prev) => (prev ? { ...prev, is_registered: true } : prev));
                    setRegMessage(
                      `${res.message ?? 'Registered'} (${res.registration_reference ?? `KTR-${event.id}`})`,
                    );
                  })
                  .catch((err) => setErrorMsg(normalizeAxiosError(err).message))
                  .finally(() => setIsRegistering(false));
              }}
            >
              Register Now
            </KinetraButton>
          ) : null}
          <Link to={`/events/${event.id}/enter`}>
            <KinetraButton variant={event.is_registered ? 'primary' : 'outline'}>
              {event.is_registered ? 'View Entry Pass Preview' : 'Preview Race Entry'}
            </KinetraButton>
          </Link>
          {event.linked_challenge_id ? (
            <Link to={`/community/challenges/${event.linked_challenge_id}`}>
              <KinetraButton variant="outline" leftIcon={<Trophy size={14} />}>
                Open Linked Challenge
              </KinetraButton>
            </Link>
          ) : null}
        </div>
      </KinetraCard>
    </div>
  );
}

export function RaceEntryPreviewPage() {
  const { eventId } = useParams<{ eventId: string }>();
  const navigate = useNavigate();
  const [category, setCategory] = useState('Open');
  const [emergencyContact, setEmergencyContact] = useState('');

  useDocumentTitle(`Race Entry Preview — ${envConfig.appName}`);

  return (
    <div className="mx-auto max-w-xl space-y-6">
      <Link to={`/events/${eventId ?? ''}`}>
        <KinetraButton variant="ghost" size="sm" leftIcon={<ArrowLeft size={14} />}>
          Back to Event
        </KinetraButton>
      </Link>

      <KinetraBanner tone="warning" title="Frontend Preview Only">
        No <code>event_register.php</code> endpoint exists in <code>kinetra-backend/api/</code>. Completing this form previews the Android <code>RaceEntryScreen</code> flow locally without modifying database registrations.
      </KinetraBanner>

      <KinetraCard padding="lg" className="space-y-4">
        <KinetraSelect
          label="Entry Wave / Category"
          value={category}
          onChange={(e) => setCategory(e.target.value)}
          options={[
            { value: 'Open', label: 'Open Wave' },
            { value: 'Club', label: 'Club Athlete' },
            { value: 'Elite', label: 'Championship / Elite' },
          ]}
        />
        <KinetraInput
          label="Emergency Contact (Preview)"
          placeholder="Name & phone"
          value={emergencyContact}
          onChange={(e) => setEmergencyContact(e.target.value)}
        />
        <KinetraButton
          fullWidth
          onClick={() => navigate(`/events/${eventId ?? '0'}/confirmed`)}
        >
          Preview Confirmation Screen
        </KinetraButton>
      </KinetraCard>
    </div>
  );
}

export function RaceConfirmedPreviewPage() {
  useDocumentTitle(`Entry Confirmed Preview — ${envConfig.appName}`);
  return (
    <div className="mx-auto max-w-xl space-y-6">
      <KinetraCard padding="lg" className="text-center space-y-4">
        <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-status-success/15 text-status-success">
          <CheckCircle2 size={24} />
        </div>
        <KinetraBadge tone="warning">Simulated UI Preview</KinetraBadge>
        <h2 className="text-xl font-extrabold text-ink-primary">
          Entry Preview Complete
        </h2>
        <p className="text-xs text-ink-gray leading-relaxed">
          Mirrors Android <code>ConfirmedScreen</code>. No backend registration row or payment transaction was created.
        </p>
        <div className="flex justify-center gap-2.5 pt-2">
          <Link to={ROUTE_PATHS.EVENTS}>
            <KinetraButton>Back to Events</KinetraButton>
          </Link>
          <Link to={ROUTE_PATHS.HOME}>
            <KinetraButton variant="outline">Home</KinetraButton>
          </Link>
        </div>
      </KinetraCard>
    </div>
  );
}

export function RaceLogPage() {
  useDocumentTitle(`Race Log — ${envConfig.appName}`);
  const [registeredEvents, setRegisteredEvents] = useState<EventDto[]>([]);
  const [officialActivities, setOfficialActivities] = useState<BackendActivityDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    async function load() {
      setIsLoading(true);
      const [evRes, actRes] = await Promise.allSettled([
        communityService.getEvents(),
        activityService.getMyActivities({ page: 1, limit: 50 }),
      ]);
      if (!active) return;

      if (evRes.status === 'fulfilled') {
        setRegisteredEvents(
          (evRes.value.events ?? []).filter((e) => e.is_registered),
        );
      } else {
        setErrorMsg(normalizeAxiosError(evRes.reason).message);
      }

      if (actRes.status === 'fulfilled') {
        setOfficialActivities(
          (actRes.value.activities ?? []).filter(
            (a) => a.source === 'official_result',
          ),
        );
      }
      setIsLoading(false);
    }
    void load();
    return () => {
      active = false;
    };
  }, []);

  const eventCols: DataTableColumn<EventDto>[] = [
    { key: 'title', header: 'Registered Event', render: (r) => r.title },
    { key: 'sport', header: 'Sport', render: (r) => r.sport },
    { key: 'date', header: 'Date', render: (r) => formatDateShort(r.event_date) },
    { key: 'venue', header: 'Venue', render: (r) => r.venue },
  ];

  const actCols: DataTableColumn<BackendActivityDto>[] = [
    { key: 'type', header: 'Official Result', render: (r) => r.activity_type },
    {
      key: 'dist',
      header: 'Distance',
      align: 'right',
      numeric: true,
      render: (r) => `${formatDistanceKm(Number(r.distance_km))} km`,
    },
    {
      key: 'dur',
      header: 'Time',
      align: 'right',
      numeric: true,
      render: (r) => formatDurationSeconds(Number(r.duration_seconds)),
    },
    { key: 'date', header: 'Date', render: (r) => formatDateShort(r.activity_date) },
  ];

  return (
    <div className="space-y-6">
      {errorMsg ? <KinetraBanner tone="error">{errorMsg}</KinetraBanner> : null}

      <div className="space-y-3">
        <h3 className="text-base font-bold text-ink-primary">
          Registered Events ({registeredEvents.length})
        </h3>
        <DataTable
          columns={eventCols}
          data={registeredEvents}
          rowKey={(r) => r.id}
          isLoading={isLoading}
          emptyTitle="No registered events"
          emptyDescription="Events marked registered in the database will appear here."
        />
      </div>

      <div className="space-y-3">
        <h3 className="text-base font-bold text-ink-primary">
          Official Race Results ({officialActivities.length})
        </h3>
        <DataTable
          columns={actCols}
          data={officialActivities}
          rowKey={(r) => r.id}
          isLoading={isLoading}
          emptyTitle="No official race results"
          emptyDescription="Activities with source 'official_result' will appear here."
        />
      </div>
    </div>
  );
}
