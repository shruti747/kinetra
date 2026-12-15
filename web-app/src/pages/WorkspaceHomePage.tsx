import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  ArrowRight,
  Bell,
  Calendar,
  Flame,
  Map,
  MapPin,
  Play,
  RefreshCw,
  Timer,
  Trophy,
  Users,
} from 'lucide-react';
import {
  ActivityBarChart,
  type ChartBarPoint,
} from '../components/ActivityBarChart';
import {
  DataTable,
  EmptyState,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  MetricCard,
  MetricCardSkeleton,
  ModalDialog,
  ProgressTrack,
  SectionHeader,
  Skeleton,
  type DataTableColumn,
} from '../components/ui';
import { useAuth } from '../context/AuthContext';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { ROUTE_PATHS } from '../routes/routePaths';
import {
  activityService,
  communityService,
  normalizeAxiosError,
  profileService,
  routeService,
} from '../services';
import type {
  ActivitySummaryDto,
  AthleteProfileDto,
  BackendActivityDto,
  ChallengeDto,
  EventDto,
  LiveActivitySessionDto,
  SavedRouteServerDto,
} from '../types/api';
import { envConfig } from '../utils/env';
import {
  computeAveragePace,
  formatCurrencyGbp,
  formatDateShort,
  formatDistanceKm,
  formatDurationSeconds,
} from '../utils/formatters';

interface DashboardData {
  activities: BackendActivityDto[];
  summary: ActivitySummaryDto | null;
  events: EventDto[];
  challenges: ChallengeDto[];
  savedRoutes: SavedRouteServerDto[];
  athleteProfile: AthleteProfileDto | null;
  unreadNotifications: number;
}

const INITIAL_DATA: DashboardData = {
  activities: [],
  summary: null,
  events: [],
  challenges: [],
  savedRoutes: [],
  athleteProfile: null,
  unreadNotifications: 0,
};

export function WorkspaceHomePage() {
  useDocumentTitle(`Athlete Dashboard — ${envConfig.appName}`);
  const { user } = useAuth();

  const [data, setData] = useState<DashboardData>(INITIAL_DATA);
  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [sportFilter, setSportFilter] = useState<string>('all');
  const [selectedActivity, setSelectedActivity] =
    useState<BackendActivityDto | null>(null);
  const [liveSession, setLiveSession] = useState<LiveActivitySessionDto | null>(
    null,
  );

  const loadDashboard = useCallback(
    async (silent = false) => {
      if (!user?.id) return;
      if (!silent) setIsLoading(true);
      else setIsRefreshing(true);
      setErrorMsg(null);

      const results = await Promise.allSettled([
        activityService.getMyActivities({ page: 1, limit: 30 }),
        communityService.getEvents(),
        communityService.getChallenges({ filter: 'joined', page: 1 }),
        routeService.getSavedRoutes(),
        communityService.getAthleteProfile(user.id),
        profileService.getNotifications(user.id),
      ]);

      const failures: string[] = [];
      const next: DashboardData = { ...INITIAL_DATA };

      if (results[0].status === 'fulfilled') {
        next.activities = results[0].value.activities ?? [];
        next.summary = results[0].value.summary ?? null;
      } else {
        failures.push(`Activities: ${normalizeAxiosError(results[0].reason).message}`);
      }

      if (results[1].status === 'fulfilled') {
        next.events = results[1].value.events ?? [];
      } else {
        failures.push(`Events: ${normalizeAxiosError(results[1].reason).message}`);
      }

      if (results[2].status === 'fulfilled') {
        next.challenges = results[2].value.challenges ?? [];
      }

      if (results[3].status === 'fulfilled') {
        next.savedRoutes = results[3].value.routes ?? [];
      }

      if (results[4].status === 'fulfilled') {
        next.athleteProfile = results[4].value.athlete ?? null;
      }

      if (results[5].status === 'fulfilled') {
        next.unreadNotifications = results[5].value.unread_count ?? 0;
      }

      setData(next);
      if (failures.length > 0 && next.activities.length === 0 && next.events.length === 0) {
        setErrorMsg(failures[0]);
      } else if (failures.length > 0) {
        setErrorMsg(`Partial data loaded: ${failures[0]}`);
      }

      setIsLoading(false);
      setIsRefreshing(false);
    },
    [user?.id],
  );

  useEffect(() => {
    void loadDashboard(false);
  }, [loadDashboard]);

  // Authenticated 10-second polling for live in-progress Android GPS activity
  useEffect(() => {
    if (!user?.id) return;
    let active = true;
    let lastSessionId: string | null = null;

    async function pollLive() {
      const controller = new AbortController();
      try {
        const res = await activityService.getLiveStatus(controller.signal);
        if (!active) return;
        const current = res.live_session ?? null;
        if (lastSessionId && !current) {
          void loadDashboard(true);
        }
        lastSessionId = current?.client_session_id ?? null;
        setLiveSession(current);
      } catch {
        // Ignore transient polling failures
      }
    }

    void pollLive();
    const timer = window.setInterval(() => {
      void pollLive();
    }, 10_000);

    return () => {
      active = false;
      window.clearInterval(timer);
    };
  }, [loadDashboard, user?.id]);

  const filteredActivities = useMemo(() => {
    if (sportFilter === 'all') return data.activities;
    return data.activities.filter(
      (a) => a.activity_type.toLowerCase() === sportFilter,
    );
  }, [data.activities, sportFilter]);

  const stats = useMemo(() => {
    const s = data.summary;
    const totalKm =
      s?.total_distance_km ??
      data.activities.reduce((sum, item) => sum + Number(item.distance_km || 0), 0);
    const totalDurationSec =
      s?.total_duration_seconds ??
      data.activities.reduce(
        (sum, item) => sum + Number(item.duration_seconds || 0),
        0,
      );
    const workoutsCount = s?.total_activities ?? data.activities.length;
    const avgPace = computeAveragePace(totalKm, totalDurationSec);
    const registeredEventsCount = data.events.filter(
      (e) => e.is_registered,
    ).length;

    const sumSport = (sport: string) =>
      data.activities
        .filter((a) => a.activity_type.toLowerCase() === sport)
        .reduce((acc, a) => acc + Number(a.distance_km || 0), 0);

    return {
      totalKm,
      totalDurationSec,
      avgPace,
      workoutsCount,
      walkingKm: s?.walking_distance_km ?? sumSport('walking'),
      runningKm: s?.running_distance_km ?? sumSport('running'),
      cyclingKm: s?.cycling_distance_km ?? sumSport('cycling'),
      weeklyKm: s?.weekly_distance_km ?? totalKm,
      monthlyKm: s?.monthly_distance_km ?? totalKm,
      savedRoutesCount: data.savedRoutes.length,
      registeredEventsCount,
      followersCount: data.athleteProfile?.followers_count ?? 0,
      joinedChallengesCount: data.challenges.length,
    };
  }, [data]);

  const chartPoints = useMemo<ChartBarPoint[]>(() => {
    return [...filteredActivities]
      .slice(0, 7)
      .reverse()
      .map((act) => ({
        id: act.id,
        label: formatDateShort(act.activity_date).replace(/ \d{4}$/, ''),
        value: Number(act.distance_km || 0),
        sublabel: act.activity_type,
      }));
  }, [filteredActivities]);

  const activityColumns: DataTableColumn<BackendActivityDto>[] = [
    {
      key: 'activity_type',
      header: 'Activity',
      sortValue: (row) => row.activity_type,
      render: (row) => (
        <div>
          <div className="font-semibold capitalize text-ink-primary">
            {row.activity_type}
          </div>
          <div className="text-xs text-ink-muted">
            {formatDateShort(row.activity_date)}
          </div>
        </div>
      ),
    },
    {
      key: 'distance_km',
      header: 'Distance',
      align: 'right',
      numeric: true,
      sortValue: (row) => Number(row.distance_km),
      render: (row) => `${formatDistanceKm(Number(row.distance_km))} km`,
    },
    {
      key: 'duration_seconds',
      header: 'Duration',
      align: 'right',
      numeric: true,
      sortValue: (row) => Number(row.duration_seconds),
      render: (row) => formatDurationSeconds(Number(row.duration_seconds)),
    },
    {
      key: 'average_pace',
      header: 'Pace',
      align: 'right',
      numeric: true,
      render: (row) => row.average_pace || '—',
    },
    {
      key: 'verification_status',
      header: 'Status',
      render: (row) => (
        <KinetraBadge
          size="sm"
          tone={
            row.verification_status === 'verified'
              ? 'success'
              : row.verification_status === 'rejected'
                ? 'danger'
                : 'neutral'
          }
        >
          {row.verification_status}
        </KinetraBadge>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Top Athlete Header Card */}
      <KinetraCard padding="lg">
        <div className="flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <KinetraBadge tone="brand">Athlete Dashboard</KinetraBadge>
              {data.athleteProfile?.college_name ? (
                <KinetraBadge tone="neutral">
                  {data.athleteProfile.college_name}
                </KinetraBadge>
              ) : null}
            </div>
            <h2 className="mt-2.5 text-2xl font-extrabold text-ink-primary sm:text-3xl">
              Welcome back, {user?.name ?? 'Athlete'}
            </h2>
            <p className="mt-1 text-sm text-ink-gray">
              <span className="inline-flex items-center gap-1">
                <MapPin size={13} className="text-brand-primary" />
                {user?.location || 'Location not set'}
              </span>{' '}
              · {user?.preferred_sports || 'Running · Cycling'}
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5 shrink-0">
            <KinetraButton
              variant="outline"
              size="sm"
              loading={isRefreshing}
              leftIcon={<RefreshCw size={14} />}
              onClick={() => void loadDashboard(true)}
            >
              Refresh Data
            </KinetraButton>
            <Link to={ROUTE_PATHS.LIVE_TRACKING}>
              <KinetraButton size="sm" leftIcon={<Play size={14} />}>
                Start Activity
              </KinetraButton>
            </Link>
            <Link to={ROUTE_PATHS.ROUTES}>
              <KinetraButton variant="secondary" size="sm" leftIcon={<Map size={14} />}>
                Plan Route
              </KinetraButton>
            </Link>
          </div>
        </div>
      </KinetraCard>

      {errorMsg ? (
        <KinetraBanner
          tone="error"
          title="Could not load all dashboard metrics"
          action={
            <KinetraButton
              size="sm"
              variant="outline"
              onClick={() => void loadDashboard(false)}
            >
              Retry
            </KinetraButton>
          }
        >
          {errorMsg}
        </KinetraBanner>
      ) : null}

      {liveSession ? (
        <KinetraCard
          padding="lg"
          className="border-brand-primary/40 bg-brand-tint/40"
        >
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div className="space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <KinetraBadge
                  tone={liveSession.status === 'paused' ? 'warning' : 'success'}
                >
                  {liveSession.status === 'paused'
                    ? 'Live Session · Paused'
                    : 'Live Session · In Progress'}
                </KinetraBadge>
                <span className="text-xs font-semibold capitalize text-ink-primary">
                  {liveSession.activity_type}
                </span>
                <span className="text-xs text-ink-muted">
                  · {liveSession.device_provider || 'Phone GPS'}
                </span>
              </div>
              <div className="text-sm font-bold text-ink-primary">
                {formatDistanceKm(liveSession.distance_km)} km ·{' '}
                {formatDurationSeconds(liveSession.duration_seconds)} ·{' '}
                {liveSession.current_pace || liveSession.average_pace || '—'} /km ·{' '}
                {liveSession.current_speed_kmh.toFixed(1)} km/h
              </div>
              <div className="text-[11px] text-ink-muted">
                Last server sync: {liveSession.last_heartbeat_at}
              </div>
            </div>
            <KinetraBadge tone="brand">Auto-syncing (10s)</KinetraBadge>
          </div>
        </KinetraCard>
      ) : null}

      {/* Real Computed Telemetry KPIs */}
      {isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCardSkeleton />
          <MetricCardSkeleton />
          <MetricCardSkeleton />
          <MetricCardSkeleton />
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCard
            label="Logged Distance"
            value={formatDistanceKm(stats.totalKm)}
            unit="km"
            subtext={`${stats.workoutsCount} recorded sessions`}
            icon={<Activity size={16} />}
          />
          <MetricCard
            label="Active Time"
            value={formatDurationSeconds(stats.totalDurationSec)}
            subtext={`Avg pace ${stats.avgPace} /km`}
            icon={<Timer size={16} />}
          />
          <MetricCard
            label="Saved Courses"
            value={stats.savedRoutesCount}
            unit="routes"
            subtext={`${stats.registeredEventsCount} registered events`}
            icon={<Map size={16} />}
          />
          <MetricCard
            label="Community & Goals"
            value={stats.joinedChallengesCount}
            unit="challenges"
            subtext={`${stats.followersCount} followers · ${data.unreadNotifications} unread alerts`}
            icon={<Users size={16} />}
          />
        </div>
      )}

      {!isLoading ? (
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          <KinetraCard padding="sm">
            <div className="k-eyebrow">Weekly Distance</div>
            <div className="mt-1 text-lg font-extrabold text-ink-primary">
              {formatDistanceKm(stats.weeklyKm)} km
            </div>
          </KinetraCard>
          <KinetraCard padding="sm">
            <div className="k-eyebrow">Monthly Distance</div>
            <div className="mt-1 text-lg font-extrabold text-ink-primary">
              {formatDistanceKm(stats.monthlyKm)} km
            </div>
          </KinetraCard>
          <KinetraCard padding="sm">
            <div className="k-eyebrow">Walking</div>
            <div className="mt-1 text-lg font-extrabold text-ink-primary">
              {formatDistanceKm(stats.walkingKm)} km
            </div>
          </KinetraCard>
          <KinetraCard padding="sm">
            <div className="k-eyebrow">Running</div>
            <div className="mt-1 text-lg font-extrabold text-ink-primary">
              {formatDistanceKm(stats.runningKm)} km
            </div>
          </KinetraCard>
          <KinetraCard padding="sm">
            <div className="k-eyebrow">Cycling</div>
            <div className="mt-1 text-lg font-extrabold text-ink-primary">
              {formatDistanceKm(stats.cyclingKm)} km
            </div>
          </KinetraCard>
        </div>
      ) : null}

      {/* Main Split: Activity Volume Chart + Recent Activities Table vs Events & Challenges */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="lg:col-span-8 space-y-6">
          {/* Chart */}
          <KinetraCard>
            <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
              <div>
                <div className="k-eyebrow">Recent Session Volume</div>
                <h3 className="text-base font-bold text-ink-primary">
                  Distance by Activity (km)
                </h3>
              </div>

              <div className="flex flex-wrap gap-1.5">
                {['all', 'running', 'cycling', 'walking'].map((sport) => (
                  <button
                    key={sport}
                    type="button"
                    onClick={() => setSportFilter(sport)}
                    className={`rounded-full border px-3 py-1 text-xs font-semibold capitalize transition-colors ${
                      sportFilter === sport
                        ? 'border-brand-primary bg-brand-tint text-brand-primary'
                        : 'border-surface-border text-ink-gray hover:text-ink-primary'
                    }`}
                  >
                    {sport}
                  </button>
                ))}
              </div>
            </div>

            {isLoading ? (
              <Skeleton className="h-44 w-full" />
            ) : (
              <ActivityBarChart
                points={chartPoints}
                unit="km"
                emptyTitle="No recorded sessions yet"
                emptyDescription="Sync a workout from Android or log an activity to visualize your distance trend."
              />
            )}
          </KinetraCard>

          {/* Recent Activities Table */}
          <div className="space-y-3">
            <SectionHeader
              eyebrow="activities_get.php"
              title="Recent Activities"
              action={
                <Link
                  to={ROUTE_PATHS.HISTORY}
                  className="inline-flex items-center gap-1 text-xs font-bold text-brand-primary hover:underline"
                >
                  <span>Full History</span>
                  <ArrowRight size={13} />
                </Link>
              }
            />

            <DataTable
              columns={activityColumns}
              data={filteredActivities.slice(0, 8)}
              rowKey={(row) => row.id}
              isLoading={isLoading}
              emptyTitle="No activities recorded"
              emptyDescription="No matching workout entries were returned from the database for your account."
              emptyAction={
                <Link to={ROUTE_PATHS.LIVE_TRACKING}>
                  <KinetraButton size="sm" leftIcon={<Play size={14} />}>
                    Record Activity
                  </KinetraButton>
                </Link>
              }
              onRowClick={(row) => setSelectedActivity(row)}
            />
          </div>
        </div>

        {/* Right Column: Upcoming Events, Active Challenges, Quick Links */}
        <div className="lg:col-span-4 space-y-6">
          {/* Upcoming Events */}
          <KinetraCard>
            <div className="flex items-center justify-between gap-2 mb-3.5">
              <div>
                <div className="k-eyebrow">events_list.php</div>
                <h3 className="text-base font-bold text-ink-primary">
                  Upcoming Events
                </h3>
              </div>
              <Link
                to={ROUTE_PATHS.EVENTS}
                className="text-xs font-bold text-brand-primary hover:underline"
              >
                View all
              </Link>
            </div>

            {isLoading ? (
              <div className="space-y-2.5">
                <Skeleton className="h-16 w-full" />
                <Skeleton className="h-16 w-full" />
              </div>
            ) : data.events.length === 0 ? (
              <EmptyState
                icon={<Calendar size={18} />}
                title="No upcoming events"
                description="Published events from the backend will appear here."
                className="py-6"
              />
            ) : (
              <div className="space-y-2.5">
                {data.events.slice(0, 3).map((ev) => (
                  <Link
                    key={ev.id}
                    to={`/events/${ev.id}`}
                    className="block rounded-k-chip border border-surface-border bg-surface-base p-3 hover:border-brand-primary/50 transition-colors"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="font-bold text-xs text-ink-primary">
                        {ev.title}
                      </div>
                      <KinetraBadge
                        size="sm"
                        tone={ev.is_registered ? 'success' : 'neutral'}
                      >
                        {ev.is_registered ? 'Registered' : formatCurrencyGbp(Number(ev.entry_fee || 0))}
                      </KinetraBadge>
                    </div>
                    <div className="mt-1 text-[11px] text-ink-gray">
                      {formatDateShort(ev.event_date)} · {ev.venue}
                    </div>
                  </Link>
                ))}
              </div>
            )}
          </KinetraCard>

          {/* Active Challenges */}
          <KinetraCard>
            <div className="flex items-center justify-between gap-2 mb-3.5">
              <div>
                <div className="k-eyebrow">challenges_list.php</div>
                <h3 className="text-base font-bold text-ink-primary">
                  Joined Challenges
                </h3>
              </div>
              <Link
                to={ROUTE_PATHS.CHALLENGES}
                className="text-xs font-bold text-brand-primary hover:underline"
              >
                Explore
              </Link>
            </div>

            {isLoading ? (
              <div className="space-y-2.5">
                <Skeleton className="h-16 w-full" />
              </div>
            ) : data.challenges.length === 0 ? (
              <EmptyState
                icon={<Trophy size={18} />}
                title="No joined challenges"
                description="Join a club or public challenge to track progress."
                className="py-6"
              />
            ) : (
              <div className="space-y-3">
                {data.challenges.slice(0, 3).map((ch) => (
                  <Link
                    key={ch.id}
                    to={`/community/challenges/${ch.id}`}
                    className="block rounded-k-chip border border-surface-border bg-surface-base p-3 hover:border-brand-primary/50 transition-colors"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-ink-primary truncate">
                        {ch.title}
                      </span>
                      <span className="k-tabular text-[11px] font-bold text-brand-primary shrink-0">
                        {Number(ch.my_progress).toFixed(1)} / {Number(ch.target_value)}
                      </span>
                    </div>
                    <ProgressTrack
                      value={Number(ch.my_progress)}
                      max={Number(ch.target_value)}
                      className="mt-2"
                    />
                  </Link>
                ))}
              </div>
            )}
          </KinetraCard>

          {/* Quick Links */}
          <KinetraCard>
            <div className="k-eyebrow mb-3">Quick Navigation</div>
            <div className="grid grid-cols-2 gap-2">
              <Link to={ROUTE_PATHS.COMMUNITY}>
                <KinetraButton variant="outline" size="sm" fullWidth leftIcon={<Users size={13} />}>
                  Community
                </KinetraButton>
              </Link>
              <Link to={ROUTE_PATHS.NOTIFICATIONS}>
                <KinetraButton variant="outline" size="sm" fullWidth leftIcon={<Bell size={13} />}>
                  Alerts ({data.unreadNotifications})
                </KinetraButton>
              </Link>
              <Link to={ROUTE_PATHS.AI_COACH}>
                <KinetraButton variant="outline" size="sm" fullWidth leftIcon={<Flame size={13} />}>
                  AI Coach
                </KinetraButton>
              </Link>
              <Link to={ROUTE_PATHS.ORGANIZER}>
                <KinetraButton variant="outline" size="sm" fullWidth>
                  Organizer View
                </KinetraButton>
              </Link>
            </div>
          </KinetraCard>
        </div>
      </div>

      {/* Activity Telemetry Detail Modal */}
      <ModalDialog
        open={Boolean(selectedActivity)}
        onClose={() => setSelectedActivity(null)}
        eyebrow="Session Telemetry"
        title={
          selectedActivity
            ? `${selectedActivity.activity_type.toUpperCase()} · ${formatDateShort(selectedActivity.activity_date)}`
            : ''
        }
        footer={
          <KinetraButton onClick={() => setSelectedActivity(null)}>
            Close
          </KinetraButton>
        }
      >
        {selectedActivity ? (
          <dl className="grid grid-cols-2 gap-3 text-sm">
            <div className="rounded-k-chip border border-surface-border bg-surface-base p-3">
              <dt className="k-eyebrow">Distance</dt>
              <dd className="k-tabular mt-1 font-bold text-ink-primary">
                {formatDistanceKm(Number(selectedActivity.distance_km))} km
              </dd>
            </div>
            <div className="rounded-k-chip border border-surface-border bg-surface-base p-3">
              <dt className="k-eyebrow">Duration</dt>
              <dd className="k-tabular mt-1 font-bold text-ink-primary">
                {formatDurationSeconds(Number(selectedActivity.duration_seconds))}
              </dd>
            </div>
            <div className="rounded-k-chip border border-surface-border bg-surface-base p-3">
              <dt className="k-eyebrow">Average Pace</dt>
              <dd className="k-tabular mt-1 font-bold text-ink-primary">
                {selectedActivity.average_pace || '—'}
              </dd>
            </div>
            <div className="rounded-k-chip border border-surface-border bg-surface-base p-3">
              <dt className="k-eyebrow">Source</dt>
              <dd className="mt-1 font-semibold capitalize text-ink-primary">
                {selectedActivity.source.replace('_', ' ')}
              </dd>
            </div>
            <div className="rounded-k-chip border border-surface-border bg-surface-base p-3">
              <dt className="k-eyebrow">Heart Rate</dt>
              <dd className="k-tabular mt-1 font-bold text-ink-primary">
                {selectedActivity.average_heart_rate
                  ? `${selectedActivity.average_heart_rate} bpm`
                  : '—'}
              </dd>
            </div>
            <div className="rounded-k-chip border border-surface-border bg-surface-base p-3">
              <dt className="k-eyebrow">Calories</dt>
              <dd className="k-tabular mt-1 font-bold text-ink-primary">
                {selectedActivity.calories_burned
                  ? `${selectedActivity.calories_burned} kcal`
                  : '—'}
              </dd>
            </div>
          </dl>
        ) : null}
      </ModalDialog>
    </div>
  );
}
