import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { Link } from 'react-router-dom';
import {
  BarChart3,
  Bell,
  Calendar,
  CalendarPlus,
  CheckCircle2,
  ClipboardCheck,
  Flag,
  LayoutDashboard,
  RefreshCw,
  Settings,
  ShieldAlert,
  ShieldCheck,
  Trophy,
  Users,
} from 'lucide-react';
import {
  DataTable,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  MetricCard,
  MetricCardSkeleton,
  SectionHeader,
  type DataTableColumn,
} from '../components/ui';
import { AdminApprovalQueueSection } from '../components/organizer/AdminApprovalQueueSection';
import { BibManagementSection } from '../components/organizer/BibManagementSection';
import { EventAnalyticsSection } from '../components/organizer/EventAnalyticsSection';
import { EventCheckInSection } from '../components/organizer/EventCheckInSection';
import { EventCreationForm } from '../components/organizer/EventCreationForm';
import { EventsManagementSection } from '../components/organizer/EventsManagementSection';
import { OrganizerVerificationSection } from '../components/organizer/OrganizerVerificationSection';
import { ParticipantsSection } from '../components/organizer/ParticipantsSection';
import {
  EventApprovalBadge,
  formatStatusLabel,
  getVerificationTone,
} from '../components/organizer/StatusBadgeHelpers';
import { useAuth } from '../context/AuthContext';
import { useAppStore } from '../hooks/useAppStore';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { ROUTE_PATHS } from '../routes/routePaths';
import {
  communityService,
  normalizeAxiosError,
  organizerService,
  profileService,
} from '../services';
import type {
  OrganizerDocumentDto,
  OrganizerEventDto,
  OrganizerHistoryDto,
  OrganizerProfileDto,
  PaymentIntegrationStatus,
} from '../services/organizerService';
import type { ChallengeDto, ClubDto, NotificationItemDto } from '../types/api';
import { envConfig } from '../utils/env';
import { formatDateShort } from '../utils/formatters';

type OrganizerTab =
  | 'overview'
  | 'events'
  | 'create_event'
  | 'participants'
  | 'checkin_bibs'
  | 'clubs'
  | 'challenges'
  | 'analytics'
  | 'verification'
  | 'notifications'
  | 'settings'
  | 'admin_review';

export function OrganizerDashboardPage() {
  useDocumentTitle(`Organizer Dashboard — ${envConfig.appName}`);
  const { user } = useAuth();
  const { setWorkspaceRole } = useAppStore();

  const [activeTab, setActiveTab] = useState<OrganizerTab>('overview');
  const [checkinSubTab, setCheckinSubTab] = useState<'checkin' | 'bibs'>('checkin');
  const [selectedEventId, setSelectedEventId] = useState<number | null>(null);
  const [editingEvent, setEditingEvent] = useState<OrganizerEventDto | null>(null);

  const [platformRole, setPlatformRole] = useState<'athlete' | 'platform_admin'>('athlete');
  const [profile, setProfile] = useState<OrganizerProfileDto | null>(null);
  const [documents, setDocuments] = useState<OrganizerDocumentDto[]>([]);
  const [history, setHistory] = useState<OrganizerHistoryDto[]>([]);
  const [smtpConfigured, setSmtpConfigured] = useState(false);
  const [paymentStatus, setPaymentStatus] = useState<PaymentIntegrationStatus | null>(null);

  const [events, setEvents] = useState<OrganizerEventDto[]>([]);
  const [challenges, setChallenges] = useState<ChallengeDto[]>([]);
  const [myClubs, setMyClubs] = useState<ClubDto[]>([]);
  const [notifications, setNotifications] = useState<NotificationItemDto[]>([]);

  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loadOrganizerData = useCallback(async (silent = false) => {
    if (!silent) setIsLoading(true);
    else setIsRefreshing(true);
    setErrorMsg(null);

    const results = await Promise.allSettled([
      organizerService.getProfile(),
      organizerService.getEvents(),
      communityService.getChallenges({ filter: 'all', page: 1 }),
      communityService.getClubs({ tab: 'my', page: 1, limit: 25 }),
      profileService.getNotifications(user?.id ?? 0),
    ]);

    const errors: string[] = [];

    if (results[0].status === 'fulfilled') {
      const p = results[0].value;
      setPlatformRole(p.platform_role);
      setProfile(p.profile);
      setDocuments(p.documents ?? []);
      setHistory(p.history ?? []);
      setSmtpConfigured(Boolean(p.smtp_configured));
      setPaymentStatus(p.payment_integration);
    } else {
      errors.push(normalizeAxiosError(results[0].reason).message);
    }

    if (results[1].status === 'fulfilled') {
      const loadedEvents = results[1].value.events ?? [];
      setEvents(loadedEvents);
      setSelectedEventId((prev) =>
        prev && loadedEvents.some((e) => e.id === prev)
          ? prev
          : loadedEvents[0]?.id ?? null,
      );
    } else {
      errors.push(normalizeAxiosError(results[1].reason).message);
    }

    if (results[2].status === 'fulfilled') {
      setChallenges(results[2].value.challenges ?? []);
    }
    if (results[3].status === 'fulfilled') {
      setMyClubs(results[3].value.clubs ?? []);
    }
    if (results[4].status === 'fulfilled') {
      setNotifications(results[4].value.notifications ?? []);
    }

    if (errors.length > 0) {
      setErrorMsg(errors[0]);
    }

    setIsLoading(false);
    setIsRefreshing(false);
  }, [user?.id]);

  useEffect(() => {
    setWorkspaceRole('organizer');
    void loadOrganizerData(false);
  }, [loadOrganizerData, setWorkspaceRole]);

  const isVerifiedOrganizer = profile?.verification_status === 'verified';
  const managedClubs = useMemo(
    () =>
      myClubs.filter(
        (c) => c.membership_status === 'admin' || c.membership_status === 'moderator',
      ),
    [myClubs],
  );

  const totalRegistrations = useMemo(
    () => events.reduce((sum, ev) => sum + Number(ev.registration_count || 0), 0),
    [events],
  );
  const totalCheckIns = useMemo(
    () => events.reduce((sum, ev) => sum + Number(ev.checked_in_count || 0), 0),
    [events],
  );
  const pendingApprovalCount = useMemo(
    () =>
      events.filter((ev) =>
        ['submitted', 'pending_approval', 'more_info_required'].includes(
          ev.approval_status,
        ),
      ).length,
    [events],
  );

  const navItems: { id: OrganizerTab; label: string; icon: ReactNode }[] = [
    { id: 'overview', label: 'Overview', icon: <LayoutDashboard size={15} /> },
    { id: 'events', label: 'My Events', icon: <Calendar size={15} /> },
    { id: 'create_event', label: 'Create Event', icon: <CalendarPlus size={15} /> },
    { id: 'participants', label: 'Participants', icon: <Users size={15} /> },
    { id: 'checkin_bibs', label: 'Check-in & Bibs', icon: <ClipboardCheck size={15} /> },
    { id: 'clubs', label: 'Clubs', icon: <Flag size={15} /> },
    { id: 'challenges', label: 'Challenges', icon: <Trophy size={15} /> },
    { id: 'analytics', label: 'Event Analytics', icon: <BarChart3 size={15} /> },
    { id: 'verification', label: 'Organizer Verification', icon: <ShieldCheck size={15} /> },
    { id: 'notifications', label: 'Notifications', icon: <Bell size={15} /> },
    { id: 'settings', label: 'Settings', icon: <Settings size={15} /> },
  ];

  if (platformRole === 'platform_admin') {
    navItems.push({
      id: 'admin_review',
      label: 'Admin Review Queue',
      icon: <ShieldAlert size={15} />,
    });
  }

  const clubColumns: DataTableColumn<ClubDto>[] = [
    {
      key: 'name',
      header: 'Club',
      render: (row) => (
        <div>
          <div className="font-semibold text-ink-primary">{row.name}</div>
          <div className="text-xs text-ink-muted">{row.category}</div>
        </div>
      ),
    },
    {
      key: 'membership_status',
      header: 'Role',
      render: (row) => <KinetraBadge size="sm">{row.membership_status}</KinetraBadge>,
    },
    {
      key: 'member_count',
      header: 'Members',
      align: 'right',
      numeric: true,
      render: (row) => row.member_count,
    },
  ];

  const challengeColumns: DataTableColumn<ChallengeDto>[] = [
    {
      key: 'title',
      header: 'Challenge',
      render: (row) => (
        <div>
          <div className="font-semibold text-ink-primary">{row.title}</div>
          <div className="text-xs text-ink-muted">{row.sport_category}</div>
        </div>
      ),
    },
    {
      key: 'target_value',
      header: 'Target',
      align: 'right',
      numeric: true,
      render: (row) => `${row.target_value} ${row.goal_metric.replace('_', ' ')}`,
    },
    {
      key: 'participant_count',
      header: 'Participants',
      align: 'right',
      numeric: true,
      render: (row) => row.participant_count,
    },
  ];

  return (
    <div className="space-y-6">
      <KinetraCard padding="lg">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <KinetraBadge tone="brand">Organizer Workspace</KinetraBadge>
              <KinetraBadge tone={getVerificationTone(profile?.verification_status)}>
                {isVerifiedOrganizer
                  ? 'Verified Organizer'
                  : formatStatusLabel(profile?.verification_status ?? 'not_submitted')}
              </KinetraBadge>
              {platformRole === 'platform_admin' ? (
                <KinetraBadge tone="success">Platform Admin</KinetraBadge>
              ) : null}
            </div>
            <h2 className="mt-2.5 text-2xl font-extrabold text-ink-primary">
              {profile?.organization_name || 'KINETRA Event & Club Operations'}
            </h2>
            <p className="mt-1 text-sm text-ink-gray">
              Manage organizer verification, sports events, participant rosters, bib allocations, race-day check-in, clubs, challenges, and analytics.
            </p>
          </div>

          <div className="flex flex-wrap gap-2.5 shrink-0">
            <KinetraButton
              variant="outline"
              size="sm"
              loading={isRefreshing}
              leftIcon={<RefreshCw size={14} />}
              onClick={() => void loadOrganizerData(true)}
            >
              Refresh
            </KinetraButton>
            <Link to={ROUTE_PATHS.HOME}>
              <KinetraButton
                variant="secondary"
                size="sm"
                onClick={() => setWorkspaceRole('athlete')}
              >
                Switch to Athlete Dashboard
              </KinetraButton>
            </Link>
          </div>
        </div>
      </KinetraCard>

      {errorMsg ? (
        <KinetraBanner tone="error" title="Could not load organizer data">
          {errorMsg}
        </KinetraBanner>
      ) : null}

      <div className="grid gap-6 lg:grid-cols-12">
        <aside className="lg:col-span-3">
          <KinetraCard padding="sm">
            <nav className="flex flex-row gap-1 overflow-x-auto lg:flex-col">
              {navItems.map((item) => {
                const isActive = activeTab === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      if (item.id !== 'create_event') setEditingEvent(null);
                      setActiveTab(item.id);
                    }}
                    className={`flex items-center gap-2.5 rounded-xl px-3 py-2.5 text-left text-xs font-semibold whitespace-nowrap transition ${
                      isActive
                        ? 'bg-brand-primary text-white shadow-sm'
                        : 'text-ink-gray hover:bg-white/5 hover:text-ink-primary'
                    }`}
                  >
                    {item.icon}
                    <span>{item.label}</span>
                  </button>
                );
              })}
            </nav>
          </KinetraCard>
        </aside>

        <main className="lg:col-span-9 space-y-6">
          {activeTab === 'overview' ? (
            <>
              {!isVerifiedOrganizer ? (
                <KinetraBanner
                  tone="warning"
                  title="Complete Organizer Verification to Publish Events"
                  action={
                    <KinetraButton
                      size="sm"
                      onClick={() => setActiveTab('verification')}
                    >
                      Open Verification
                    </KinetraButton>
                  }
                >
                  Apply with your organization details, verify your official email, and submit supporting documents for KINETRA administrator review.
                </KinetraBanner>
              ) : null}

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
                    label="My Events"
                    value={events.length}
                    subtext={`${pendingApprovalCount} awaiting review`}
                    icon={<Calendar size={16} />}
                  />
                  <MetricCard
                    label="Registrations"
                    value={totalRegistrations}
                    subtext="Confirmed athlete entries"
                    icon={<Users size={16} />}
                  />
                  <MetricCard
                    label="Checked In"
                    value={totalCheckIns}
                    subtext="Verified race-day check-ins"
                    icon={<CheckCircle2 size={16} />}
                  />
                  <MetricCard
                    label="Managed Clubs"
                    value={managedClubs.length}
                    unit={`/ ${myClubs.length}`}
                    subtext="Admin or moderator role"
                    icon={<Flag size={16} />}
                  />
                </div>
              )}

              <KinetraCard padding="lg">
                <SectionHeader
                  eyebrow="Recent Submissions"
                  title="Your Events"
                  action={
                    <KinetraButton
                      size="sm"
                      leftIcon={<CalendarPlus size={14} />}
                      onClick={() => setActiveTab('create_event')}
                    >
                      Create Event
                    </KinetraButton>
                  }
                />
                {events.length === 0 ? (
                  <p className="mt-3 text-sm text-ink-muted">
                    No events yet. Create your first sports event to submit it for KINETRA review.
                  </p>
                ) : (
                  <div className="mt-4 space-y-2.5">
                    {events.slice(0, 5).map((ev) => (
                      <div
                        key={ev.id}
                        className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-border-subtle px-4 py-3"
                      >
                        <div>
                          <div className="flex items-center gap-2">
                            <span className="font-semibold text-ink-primary">{ev.title}</span>
                            <EventApprovalBadge status={ev.approval_status} />
                          </div>
                          <div className="text-xs text-ink-muted">
                            {ev.sport} • {formatDateShort(ev.event_date)} • {ev.venue}
                          </div>
                        </div>
                        <div className="text-xs font-semibold text-ink-gray">
                          {ev.registration_count} registered • {ev.checked_in_count} checked in
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </KinetraCard>
            </>
          ) : null}

          {activeTab === 'events' ? (
            <EventsManagementSection
              events={events}
              isLoading={isLoading}
              onRefresh={() => loadOrganizerData(true)}
              onEditEvent={(ev) => {
                setEditingEvent(ev);
                setActiveTab('create_event');
              }}
              onSelectEventSection={(eventId, section) => {
                setSelectedEventId(eventId);
                if (section === 'participants') setActiveTab('participants');
                else if (section === 'checkin') {
                  setCheckinSubTab('checkin');
                  setActiveTab('checkin_bibs');
                } else {
                  setActiveTab('analytics');
                }
              }}
            />
          ) : null}

          {activeTab === 'create_event' ? (
            <EventCreationForm
              isVerifiedOrganizer={isVerifiedOrganizer || platformRole === 'platform_admin'}
              editingEvent={editingEvent}
              onSaved={async () => {
                setEditingEvent(null);
                await loadOrganizerData(true);
                setActiveTab('events');
              }}
              onCancelEdit={
                editingEvent
                  ? () => {
                      setEditingEvent(null);
                      setActiveTab('events');
                    }
                  : undefined
              }
            />
          ) : null}

          {activeTab === 'participants' ? (
            <ParticipantsSection
              events={events}
              selectedEventId={selectedEventId}
              onSelectEventId={setSelectedEventId}
            />
          ) : null}

          {activeTab === 'checkin_bibs' ? (
            <div className="space-y-4">
              <div className="flex gap-2">
                <KinetraButton
                  size="sm"
                  variant={checkinSubTab === 'checkin' ? 'primary' : 'outline'}
                  onClick={() => setCheckinSubTab('checkin')}
                >
                  Event Check-In
                </KinetraButton>
                <KinetraButton
                  size="sm"
                  variant={checkinSubTab === 'bibs' ? 'primary' : 'outline'}
                  onClick={() => setCheckinSubTab('bibs')}
                >
                  Bib Number Management
                </KinetraButton>
              </div>
              {checkinSubTab === 'checkin' ? (
                <EventCheckInSection
                  events={events}
                  selectedEventId={selectedEventId}
                  onSelectEventId={setSelectedEventId}
                />
              ) : (
                <BibManagementSection
                  events={events}
                  selectedEventId={selectedEventId}
                  onSelectEventId={setSelectedEventId}
                />
              )}
            </div>
          ) : null}

          {activeTab === 'clubs' ? (
            <div className="space-y-4">
              <SectionHeader
                eyebrow="Social Clubs"
                title="Managed & Joined Clubs"
                action={
                  <Link to={ROUTE_PATHS.COMMUNITY}>
                    <KinetraButton size="sm" variant="outline">
                      Open Community Clubs
                    </KinetraButton>
                  </Link>
                }
              />
              <DataTable
                columns={clubColumns}
                data={myClubs}
                rowKey={(row) => row.id}
                isLoading={isLoading}
                emptyTitle="No clubs yet"
                emptyDescription="Create or manage a club from KINETRA Community to coordinate club events and members."
              />
            </div>
          ) : null}

          {activeTab === 'challenges' ? (
            <div className="space-y-4">
              <SectionHeader
                eyebrow="Challenges"
                title="Active Fitness Challenges"
                action={
                  <Link to={ROUTE_PATHS.CHALLENGES}>
                    <KinetraButton size="sm" variant="outline">
                      Manage Challenges
                    </KinetraButton>
                  </Link>
                }
              />
              <DataTable
                columns={challengeColumns}
                data={challenges}
                rowKey={(row) => row.id}
                isLoading={isLoading}
                emptyTitle="No active challenges"
                emptyDescription="Create distance or workout challenges to engage athletes."
              />
            </div>
          ) : null}

          {activeTab === 'analytics' ? (
            <EventAnalyticsSection
              events={events}
              selectedEventId={selectedEventId}
              onSelectEventId={setSelectedEventId}
            />
          ) : null}

          {activeTab === 'verification' ? (
            <OrganizerVerificationSection
              profile={profile}
              documents={documents}
              history={history}
              smtpConfigured={smtpConfigured}
              onUpdated={() => loadOrganizerData(true)}
            />
          ) : null}

          {activeTab === 'notifications' ? (
            <KinetraCard padding="lg">
              <h3 className="mb-4 text-lg font-bold text-ink-primary">
                Organizer &amp; Platform Notifications
              </h3>
              {notifications.length === 0 ? (
                <p className="text-sm text-ink-muted">No notifications yet.</p>
              ) : (
                <div className="space-y-2.5">
                  {notifications.map((n) => (
                    <div
                      key={n.id}
                      className="rounded-xl border border-border-subtle px-4 py-3"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-semibold text-sm text-ink-primary">
                          {n.title}
                        </span>
                        <span className="text-xs text-ink-muted">
                          {formatDateShort(n.created_at)}
                        </span>
                      </div>
                      <p className="mt-1 text-xs text-ink-gray">{n.message}</p>
                    </div>
                  ))}
                </div>
              )}
            </KinetraCard>
          ) : null}

          {activeTab === 'settings' ? (
            <KinetraCard padding="lg">
              <h3 className="mb-3 text-lg font-bold text-ink-primary">
                Organizer Platform Configuration
              </h3>
              <div className="space-y-4 text-sm text-ink-gray">
                <div className="rounded-xl border border-border-subtle p-4">
                  <div className="font-semibold text-ink-primary">Outgoing Email (SMTP)</div>
                  <p className="mt-1 text-xs">
                    {smtpConfigured
                      ? 'SMTP is configured for organizer verification emails.'
                      : 'SMTP is not configured. Add SMTP_HOST, SMTP_PORT, SMTP_USER, SMTP_PASS, and SMTP_FROM_EMAIL to kinetra-backend/.env.'}
                  </p>
                </div>
                <div className="rounded-xl border border-border-subtle p-4">
                  <div className="font-semibold text-ink-primary">Payment Gateway</div>
                  <p className="mt-1 text-xs">
                    {paymentStatus?.message ||
                      'Payment Integration Not Configured. Free event registrations are active.'}
                  </p>
                </div>
              </div>
            </KinetraCard>
          ) : null}

          {activeTab === 'admin_review' && platformRole === 'platform_admin' ? (
            <AdminApprovalQueueSection onUpdated={() => loadOrganizerData(true)} />
          ) : null}
        </main>
      </div>
    </div>
  );
}
