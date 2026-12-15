import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import {
  Flag,
  Heart,
  MessageSquare,
  Plus,
  RefreshCw,
  Search,
  Send,
  Trash2,
  Trophy,
  Users,
} from 'lucide-react';
import {
  ConfirmDialog,
  DataTable,
  EmptyState,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
  KinetraSelect,
  KinetraTextarea,
  ModalDialog,
  Skeleton,
  type DataTableColumn,
} from '../components/ui';
import { OptimizedImage } from '../components/OptimizedImage';
import { useAuth } from '../context/AuthContext';
import { useDebouncedValue } from '../hooks/useDebouncedValue';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { ROUTE_PATHS } from '../routes/routePaths';
import { communityService, normalizeAxiosError } from '../services';
import type {
  ClubDto,
  CommentDto,
  ConnectionAthleteDto,
  FeedItemDto,
  LeaderboardEntryDto,
} from '../types/api';
import { envConfig } from '../utils/env';
import {
  formatDateShort,
  formatDistanceKm,
  formatDurationSeconds,
} from '../utils/formatters';
import { resolveMediaUrl } from '../utils/media';

const CLUB_CATEGORIES = [
  'All',
  'Running',
  'Walking',
  'Cycling',
  'Swimming',
  'General Fitness',
  'Multi-Sport',
  'College Sports',
];

export function CommunityPage() {
  useDocumentTitle(`Community Hub — ${envConfig.appName}`);
  const { user } = useAuth();
  const toast = useToast();

  const [tab, setTab] = useState<'feed' | 'connections' | 'clubs' | 'leaderboard'>('feed');

  // Connections State
  const [connTab, setConnTab] = useState<'discover' | 'connections' | 'received' | 'sent'>('discover');
  const [connSearch, setConnSearch] = useState('');
  const debouncedConnSearch = useDebouncedValue(connSearch, 300);
  const [connections, setConnections] = useState<ConnectionAthleteDto[]>([]);
  const [pendingConnCount, setPendingConnCount] = useState(0);
  const [connLoading, setConnLoading] = useState(false);

  // Feed State
  const [feedScope, setFeedScope] = useState('all');
  const [feed, setFeed] = useState<FeedItemDto[]>([]);
  const [feedLoading, setFeedLoading] = useState(true);
  const [feedError, setFeedError] = useState<string | null>(null);

  // Comments Modal
  const [commentTarget, setCommentTarget] = useState<FeedItemDto | null>(null);
  const [comments, setComments] = useState<CommentDto[]>([]);
  const [commentsLoading, setCommentsLoading] = useState(false);
  const [newComment, setNewComment] = useState('');
  const [postingComment, setPostingComment] = useState(false);
  const [reportShareId, setReportShareId] = useState<number | null>(null);

  // Clubs State
  const [clubTab, setClubTab] = useState<'discover' | 'my'>('discover');
  const [clubCategory, setClubCategory] = useState('All');
  const [clubSearch, setClubSearch] = useState('');
  const debouncedClubSearch = useDebouncedValue(clubSearch, 300);
  const [clubs, setClubs] = useState<ClubDto[]>([]);
  const [clubsLoading, setClubsLoading] = useState(false);
  const [createClubOpen, setCreateClubOpen] = useState(false);
  const [clubName, setClubName] = useState('');
  const [clubDesc, setClubDesc] = useState('');
  const [clubCat, setClubCat] = useState('Running');
  const [clubVis, setClubVis] = useState('public');
  const [clubLocation, setClubLocation] = useState('');
  const [clubImageUrl, setClubImageUrl] = useState('');
  const [creatingClub, setCreatingClub] = useState(false);

  // Leaderboard State
  const [lbScope, setLbScope] = useState('global');
  const [lbPeriod, setLbPeriod] = useState('weekly');
  const [lbSport, setLbSport] = useState('running');
  const [lbEntries, setLbEntries] = useState<LeaderboardEntryDto[]>([]);
  const [lbLoading, setLbLoading] = useState(false);

  const loadFeed = useCallback(async () => {
    setFeedLoading(true);
    setFeedError(null);
    try {
      const res = await communityService.getFeed({ scope: feedScope, page: 1, limit: 20 });
      setFeed(res.feed ?? []);
    } catch (err) {
      setFeedError(normalizeAxiosError(err).message);
    } finally {
      setFeedLoading(false);
    }
  }, [feedScope]);

  const loadClubs = useCallback(async () => {
    setClubsLoading(true);
    try {
      const res = await communityService.getClubs({
        tab: clubTab,
        category: clubCategory,
        q: debouncedClubSearch.trim(),
        page: 1,
        limit: 25,
      });
      setClubs(res.clubs ?? []);
    } catch (err) {
      toast.error('Failed to load clubs', normalizeAxiosError(err).message);
    } finally {
      setClubsLoading(false);
    }
  }, [clubCategory, debouncedClubSearch, clubTab, toast]);

  const loadLeaderboard = useCallback(async () => {
    setLbLoading(true);
    try {
      const res = await communityService.getLeaderboard({
        scope: lbScope,
        period: lbPeriod,
        sport: lbSport,
        page: 1,
        limit: 25,
      });
      setLbEntries(res.entries ?? []);
    } catch (err) {
      toast.error('Failed to load leaderboard', normalizeAxiosError(err).message);
    } finally {
      setLbLoading(false);
    }
  }, [lbPeriod, lbScope, lbSport, toast]);

  const loadConnections = useCallback(async () => {
    setConnLoading(true);
    try {
      const res = await communityService.getConnections(connTab, debouncedConnSearch);
      setConnections(res.athletes ?? []);
      setPendingConnCount(res.pending_received_count ?? 0);
    } catch (err) {
      toast.error('Failed to load connections', normalizeAxiosError(err).message);
    } finally {
      setConnLoading(false);
    }
  }, [connTab, debouncedConnSearch, toast]);

  useEffect(() => {
    if (tab === 'feed') void loadFeed();
    else if (tab === 'connections') void loadConnections();
    else if (tab === 'clubs') void loadClubs();
    else void loadLeaderboard();
  }, [tab, loadFeed, loadConnections, loadClubs, loadLeaderboard]);

  const handleConnectionAction = async (
    action: 'request_connection' | 'accept_connection' | 'decline_connection' | 'cancel_connection' | 'remove_connection',
    targetUserId: number,
    connectionId?: number | null,
  ) => {
    try {
      const res = await communityService.performSocialAction({
        action,
        target_user_id: targetUserId,
        connection_id: connectionId ?? undefined,
      });
      toast.success('Connections Updated', res.message ?? 'Done.');
      void loadConnections();
    } catch (err) {
      toast.error('Action Failed', normalizeAxiosError(err).message);
    }
  };

  const handleReact = async (item: FeedItemDto) => {
    try {
      const res = await communityService.reactToShare({
        share_id: item.share_id,
        reaction_type: 'kudos',
      });
      setFeed((prev) =>
        prev.map((f) =>
          f.share_id === item.share_id
            ? {
                ...f,
                kudos_count: res.kudos_count,
                has_kudos: res.has_kudos,
                my_reaction: res.my_reaction,
              }
            : f,
        ),
      );
    } catch (err) {
      toast.error('Reaction Failed', normalizeAxiosError(err).message);
    }
  };

  const openComments = async (item: FeedItemDto) => {
    setCommentTarget(item);
    setCommentsLoading(true);
    try {
      const res = await communityService.getComments(item.share_id);
      setComments(res.comments ?? []);
    } catch (err) {
      toast.error('Could not load comments', normalizeAxiosError(err).message);
    } finally {
      setCommentsLoading(false);
    }
  };

  const handlePostComment = async (e: FormEvent) => {
    e.preventDefault();
    if (!commentTarget || !newComment.trim()) return;
    setPostingComment(true);
    try {
      const res = await communityService.postOrDeleteComment({
        action: 'add',
        share_id: commentTarget.share_id,
        comment_text: newComment.trim(),
      });
      if (res.comment) {
        setComments((prev) => [...prev, res.comment!]);
        setFeed((prev) =>
          prev.map((f) =>
            f.share_id === commentTarget.share_id
              ? { ...f, comment_count: f.comment_count + 1 }
              : f,
          ),
        );
      }
      setNewComment('');
    } catch (err) {
      toast.error('Comment Failed', normalizeAxiosError(err).message);
    } finally {
      setPostingComment(false);
    }
  };

  const handleDeleteComment = async (commentId: number) => {
    if (!commentTarget) return;
    try {
      await communityService.postOrDeleteComment({
        action: 'delete',
        comment_id: commentId,
      });
      setComments((prev) => prev.filter((c) => c.id !== commentId));
      setFeed((prev) =>
        prev.map((f) =>
          f.share_id === commentTarget.share_id
            ? { ...f, comment_count: Math.max(0, f.comment_count - 1) }
            : f,
        ),
      );
    } catch (err) {
      toast.error('Delete Failed', normalizeAxiosError(err).message);
    }
  };

  const handleReportShare = async (shareId: number) => {
    try {
      await communityService.performSocialAction({
        action: 'report',
        target_type: 'share',
        target_id: shareId,
        reason: 'Reported from KINETRA Web Community Feed',
      });
      toast.success('Report Submitted', 'Content flagged for moderation review.');
    } catch (err) {
      toast.error('Report Failed', normalizeAxiosError(err).message);
    }
  };

  const handleCreateClub = async (e: FormEvent) => {
    e.preventDefault();
    if (clubName.trim().length < 3) {
      toast.error('Invalid Name', 'Club name must be at least 3 characters.');
      return;
    }
    setCreatingClub(true);
    try {
      await communityService.createClub({
        name: clubName.trim(),
        description: clubDesc.trim() || 'KINETRA athletic club',
        category: clubCat,
        visibility: clubVis,
        icon_key: 'run',
        image_url: clubImageUrl.trim(),
        location: clubLocation.trim(),
      });
      toast.success('Club Created', `${clubName.trim()} is now active.`);
      setCreateClubOpen(false);
      setClubName('');
      setClubDesc('');
      setClubLocation('');
      setClubImageUrl('');
      void loadClubs();
    } catch (err) {
      toast.error('Create Club Failed', normalizeAxiosError(err).message);
    } finally {
      setCreatingClub(false);
    }
  };

  const handleClubJoinOrLeave = async (club: ClubDto) => {
    const isMember = ['member', 'moderator', 'admin'].includes(club.membership_status);
    const action = isMember
      ? 'leave'
      : club.visibility === 'private'
        ? 'request'
        : 'join';
    try {
      const res = await communityService.manageClubMembership({
        club_id: club.id,
        action,
      });
      toast.success('Updated Membership', res.message ?? `Action ${action} succeeded.`);
      void loadClubs();
    } catch (err) {
      toast.error('Membership Update Failed', normalizeAxiosError(err).message);
    }
  };

  const lbColumns: DataTableColumn<LeaderboardEntryDto>[] = [
    {
      key: 'rank',
      header: 'Rank',
      numeric: true,
      render: (r) => <span className="font-extrabold">#{r.rank}</span>,
    },
    {
      key: 'user_name',
      header: 'Athlete',
      render: (r) => (
        <div className="flex items-center gap-2">
          <span className="font-semibold text-ink-primary">{r.user_name}</span>
          {r.is_current_user ? <KinetraBadge size="sm" tone="brand">You</KinetraBadge> : null}
        </div>
      ),
    },
    {
      key: 'total_distance_km',
      header: 'Distance',
      align: 'right',
      numeric: true,
      render: (r) => `${formatDistanceKm(Number(r.total_distance_km))} km`,
    },
    {
      key: 'workouts_count',
      header: 'Workouts',
      align: 'right',
      numeric: true,
      render: (r) => r.workouts_count,
    },
    {
      key: 'best_pace',
      header: 'Best Pace',
      align: 'right',
      numeric: true,
      render: (r) => r.best_pace || '—',
    },
  ];

  return (
    <div className="space-y-6">
      <KinetraCard padding="md">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="inline-flex rounded-full border border-surface-border bg-surface-base p-1 text-xs">
            {(
              [
                ['feed', 'Activity Feed'],
                ['connections', pendingConnCount > 0 ? `Connections (${pendingConnCount})` : 'Connections'],
                ['clubs', 'Clubs'],
                ['leaderboard', 'Leaderboard'],
              ] as const
            ).map(([key, label]) => (
              <button
                key={key}
                type="button"
                onClick={() => setTab(key)}
                className={`rounded-full px-4 py-1.5 font-bold transition-colors ${
                  tab === key
                    ? 'bg-brand-primary text-brand-onPrimary'
                    : 'text-ink-gray hover:text-ink-primary'
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          <Link to={ROUTE_PATHS.CHALLENGES}>
            <KinetraButton size="sm" variant="outline" leftIcon={<Trophy size={14} />}>
              Challenges
            </KinetraButton>
          </Link>
        </div>
      </KinetraCard>

      {/* FEED TAB */}
      {tab === 'feed' ? (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex gap-2">
              {[
                ['all', 'All Public'],
                ['friends', 'Following'],
                ['my_clubs', 'My Clubs'],
              ].map(([val, label]) => (
                <KinetraButton
                  key={val}
                  size="sm"
                  variant={feedScope === val ? 'primary' : 'outline'}
                  onClick={() => setFeedScope(val)}
                >
                  {label}
                </KinetraButton>
              ))}
            </div>
            <KinetraButton
              size="sm"
              variant="outline"
              leftIcon={<RefreshCw size={14} />}
              onClick={() => void loadFeed()}
            >
              Refresh
            </KinetraButton>
          </div>

          {feedError ? (
            <KinetraBanner
              tone="error"
              action={
                <KinetraButton size="sm" variant="outline" onClick={() => void loadFeed()}>
                  Retry
                </KinetraButton>
              }
            >
              {feedError}
            </KinetraBanner>
          ) : null}

          {feedLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-32 w-full" />
              <Skeleton className="h-32 w-full" />
            </div>
          ) : feed.length === 0 ? (
            <KinetraCard>
              <EmptyState
                title="No feed posts yet"
                description="Share a workout from Workout History or join a club to populate the feed."
              />
            </KinetraCard>
          ) : (
            <div className="grid gap-4 md:grid-cols-2">
              {feed.map((item) => {
                const avatar = resolveMediaUrl(item.user_photo);
                return (
                  <KinetraCard
                    key={item.share_id}
                    padding="md"
                    className="flex flex-col justify-between space-y-3 transition-colors duration-150 hover:border-brand-primary/40"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex items-center gap-2.5">
                        <OptimizedImage
                          src={avatar}
                          alt={item.user_name}
                          className="h-9 w-9 rounded-full object-cover border border-surface-border"
                          fallback={
                            <div className="flex h-9 w-9 items-center justify-center rounded-full bg-brand-primary text-xs font-bold text-brand-onPrimary">
                              {item.user_name.slice(0, 2).toUpperCase()}
                            </div>
                          }
                        />
                        <div>
                          <div className="text-sm font-bold text-ink-primary">
                            {item.user_name}
                          </div>
                          <div className="text-[11px] text-ink-muted">
                            {formatDateShort(item.shared_at)}
                            {item.club_name ? ` · ${item.club_name}` : ''}
                          </div>
                        </div>
                      </div>
                      <KinetraBadge size="sm" tone="brand">
                        {item.activity_type}
                      </KinetraBadge>
                    </div>

                    {item.caption ? (
                      <p className="text-xs text-ink-secondary leading-relaxed">
                        {item.caption}
                      </p>
                    ) : null}

                    <div className="grid grid-cols-3 gap-2 rounded-k-chip border border-surface-border bg-surface-base p-2.5 text-center">
                      <div>
                        <div className="k-eyebrow">Distance</div>
                        <div className="k-tabular text-sm font-bold text-ink-primary">
                          {formatDistanceKm(Number(item.distance_km))} km
                        </div>
                      </div>
                      <div>
                        <div className="k-eyebrow">Time</div>
                        <div className="k-tabular text-sm font-bold text-ink-primary">
                          {formatDurationSeconds(Number(item.duration_seconds))}
                        </div>
                      </div>
                      <div>
                        <div className="k-eyebrow">Pace</div>
                        <div className="k-tabular text-sm font-bold text-ink-primary">
                          {item.average_pace || '—'}
                        </div>
                      </div>
                    </div>

                    <div className="flex items-center justify-between pt-1">
                      <div className="flex items-center gap-2">
                        <KinetraButton
                          size="sm"
                          variant={item.has_kudos ? 'primary' : 'outline'}
                          leftIcon={<Heart size={13} />}
                          onClick={() => void handleReact(item)}
                        >
                          {item.kudos_count}
                        </KinetraButton>
                        <KinetraButton
                          size="sm"
                          variant="outline"
                          leftIcon={<MessageSquare size={13} />}
                          onClick={() => void openComments(item)}
                        >
                          {item.comment_count}
                        </KinetraButton>
                      </div>
                      <KinetraButton
                        size="sm"
                        variant="ghost"
                        leftIcon={<Flag size={13} />}
                        onClick={() => setReportShareId(item.share_id)}
                      >
                        Report
                      </KinetraButton>
                    </div>
                  </KinetraCard>
                );
              })}
            </div>
          )}
        </div>
      ) : null}

      {/* CONNECTIONS TAB */}
      {tab === 'connections' ? (
        <div className="space-y-4">
          <KinetraCard padding="md" className="space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex flex-wrap gap-1.5">
                {(
                  [
                    ['discover', 'Discover'],
                    ['connections', 'My Connections'],
                    ['received', pendingConnCount > 0 ? `Requests (${pendingConnCount})` : 'Requests'],
                    ['sent', 'Sent'],
                  ] as const
                ).map(([k, label]) => (
                  <button
                    key={k}
                    type="button"
                    onClick={() => setConnTab(k)}
                    className={`rounded-full border px-3 py-1 text-xs font-semibold ${
                      connTab === k
                        ? 'border-brand-primary bg-brand-primary text-brand-onPrimary'
                        : 'border-surface-border bg-surface-base text-ink-gray'
                    }`}
                  >
                    {label}
                  </button>
                ))}
              </div>
              <KinetraButton
                size="sm"
                variant="outline"
                leftIcon={<RefreshCw size={13} />}
                onClick={() => void loadConnections()}
              >
                Refresh
              </KinetraButton>
            </div>
            {(connTab === 'discover' || connTab === 'connections') ? (
              <KinetraInput
                placeholder="Search athletes by name, sport, or location..."
                value={connSearch}
                onChange={(e) => setConnSearch(e.target.value)}
              />
            ) : null}
          </KinetraCard>

          {connLoading ? (
            <Skeleton className="h-40 w-full" />
          ) : connections.length === 0 ? (
            <KinetraCard>
              <EmptyState
                icon={<Users size={20} />}
                title="No athletes in this list"
                description="Search registered KINETRA athletes or manage your pending requests."
              />
            </KinetraCard>
          ) : (
            <div className="grid gap-3 md:grid-cols-2">
              {connections.map((ath) => (
                <KinetraCard key={`${connTab}_${ath.user_id}`} padding="md">
                  <div className="flex items-center justify-between gap-3">
                    <div className="min-w-0">
                      <div className="font-bold text-sm text-ink-primary truncate">{ath.name}</div>
                      <div className="text-xs text-ink-muted truncate">
                        {[ath.preferred_sports, ath.location].filter(Boolean).join(' · ') || 'KINETRA Athlete'}
                      </div>
                      <div className="mt-1 text-[11px] text-ink-gray">
                        {ath.connections_count} connections · {ath.workouts_count} workouts
                      </div>
                    </div>
                    <div className="flex items-center gap-1.5 shrink-0">
                      {ath.connection_status === 'connected' ? (
                        <KinetraButton
                          size="sm"
                          variant="outline"
                          onClick={() => void handleConnectionAction('remove_connection', ath.user_id, ath.connection_id)}
                        >
                          Remove
                        </KinetraButton>
                      ) : ath.connection_status === 'pending_sent' ? (
                        <KinetraButton
                          size="sm"
                          variant="outline"
                          onClick={() => void handleConnectionAction('cancel_connection', ath.user_id, ath.connection_id)}
                        >
                          Cancel
                        </KinetraButton>
                      ) : ath.connection_status === 'pending_received' ? (
                        <>
                          <KinetraButton
                            size="sm"
                            onClick={() => void handleConnectionAction('accept_connection', ath.user_id, ath.connection_id)}
                          >
                            Accept
                          </KinetraButton>
                          <KinetraButton
                            size="sm"
                            variant="outline"
                            onClick={() => void handleConnectionAction('decline_connection', ath.user_id, ath.connection_id)}
                          >
                            Decline
                          </KinetraButton>
                        </>
                      ) : (
                        <KinetraButton
                          size="sm"
                          onClick={() => void handleConnectionAction('request_connection', ath.user_id)}
                        >
                          Connect
                        </KinetraButton>
                      )}
                    </div>
                  </div>
                </KinetraCard>
              ))}
            </div>
          )}
        </div>
      ) : null}

      {/* CLUBS TAB */}
      {tab === 'clubs' ? (
        <div className="space-y-4">
          <KinetraCard padding="md">
            <div className="flex flex-wrap items-end justify-between gap-3">
              <div className="flex flex-wrap items-end gap-3 flex-1">
                <div className="w-56">
                  <KinetraInput
                    label="Search Clubs"
                    placeholder="Name or sport..."
                    value={clubSearch}
                    onChange={(e) => setClubSearch(e.target.value)}
                    leadingIcon={<Search size={14} />}
                  />
                </div>
                <div className="w-44">
                  <KinetraSelect
                    label="Category"
                    value={clubCategory}
                    onChange={(e) => setClubCategory(e.target.value)}
                    options={CLUB_CATEGORIES.map((c) => ({ value: c, label: c }))}
                  />
                </div>
                <div className="flex gap-1.5">
                  <KinetraButton
                    size="sm"
                    variant={clubTab === 'discover' ? 'primary' : 'outline'}
                    onClick={() => setClubTab('discover')}
                  >
                    Discover
                  </KinetraButton>
                  <KinetraButton
                    size="sm"
                    variant={clubTab === 'my' ? 'primary' : 'outline'}
                    onClick={() => setClubTab('my')}
                  >
                    My Clubs
                  </KinetraButton>
                </div>
              </div>

              <KinetraButton
                size="sm"
                leftIcon={<Plus size={14} />}
                onClick={() => setCreateClubOpen(true)}
              >
                Create Club
              </KinetraButton>
            </div>
          </KinetraCard>

          {clubsLoading ? (
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              <Skeleton className="h-40 w-full" />
              <Skeleton className="h-40 w-full" />
            </div>
          ) : clubs.length === 0 ? (
            <KinetraCard>
              <EmptyState
                icon={<Users size={20} />}
                title="No clubs found"
                description="Create a new athletic club or adjust your search filters."
              />
            </KinetraCard>
          ) : (
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {clubs.map((club) => {
                const isMember = ['member', 'moderator', 'admin'].includes(
                  club.membership_status,
                );
                return (
                  <KinetraCard
                    key={club.id}
                    padding="md"
                    className="flex flex-col justify-between gap-3 transition-colors duration-150 hover:border-brand-primary/40"
                  >
                    <div>
                      <div className="flex items-center justify-between gap-2">
                        <KinetraBadge size="sm" tone="brand">
                          {club.category}
                        </KinetraBadge>
                        <KinetraBadge size="sm" tone="neutral">
                          {club.member_count} members
                        </KinetraBadge>
                      </div>
                      <h3 className="mt-2.5 text-base font-bold text-ink-primary">
                        {club.name}
                      </h3>
                      <p className="mt-1 text-xs text-ink-gray line-clamp-2">
                        {club.description}
                      </p>
                    </div>

                    <div className="flex gap-2 border-t border-surface-subtle pt-3">
                      <Link to={`/community/clubs/${club.id}`} className="flex-1">
                        <KinetraButton size="sm" variant="outline" fullWidth>
                          Details
                        </KinetraButton>
                      </Link>
                      <KinetraButton
                        size="sm"
                        variant={isMember ? 'secondary' : 'primary'}
                        disabled={club.membership_status === 'pending'}
                        onClick={() => void handleClubJoinOrLeave(club)}
                      >
                        {isMember
                          ? 'Leave'
                          : club.membership_status === 'pending'
                            ? 'Pending'
                            : club.visibility === 'private'
                              ? 'Request'
                              : 'Join'}
                      </KinetraButton>
                    </div>
                  </KinetraCard>
                );
              })}
            </div>
          )}
        </div>
      ) : null}

      {/* LEADERBOARD TAB */}
      {tab === 'leaderboard' ? (
        <div className="space-y-4">
          <KinetraCard padding="md">
            <div className="grid gap-3 sm:grid-cols-3">
              <KinetraSelect
                label="Scope"
                value={lbScope}
                onChange={(e) => setLbScope(e.target.value)}
                options={[
                  { value: 'global', label: 'Global' },
                  { value: 'friends', label: 'Following' },
                  { value: 'college', label: 'College' },
                ]}
              />
              <KinetraSelect
                label="Period"
                value={lbPeriod}
                onChange={(e) => setLbPeriod(e.target.value)}
                options={[
                  { value: 'weekly', label: 'This Week' },
                  { value: 'monthly', label: 'This Month' },
                  { value: 'all_time', label: 'All Time' },
                ]}
              />
              <KinetraSelect
                label="Sport"
                value={lbSport}
                onChange={(e) => setLbSport(e.target.value)}
                options={[
                  { value: 'running', label: 'Running' },
                  { value: 'cycling', label: 'Cycling' },
                  { value: 'walking', label: 'Walking' },
                ]}
              />
            </div>
          </KinetraCard>

          <DataTable
            columns={lbColumns}
            data={lbEntries}
            rowKey={(r) => r.user_id}
            isLoading={lbLoading}
            emptyTitle="No leaderboard entries"
            emptyDescription="Validated workouts for this period will rank athletes here."
          />
        </div>
      ) : null}

      {/* COMMENTS MODAL */}
      <ModalDialog
        open={Boolean(commentTarget)}
        onClose={() => setCommentTarget(null)}
        title={`Comments · ${commentTarget?.user_name ?? ''}`}
      >
        <div className="space-y-4">
          {commentsLoading ? (
            <Skeleton className="h-24 w-full" />
          ) : comments.length === 0 ? (
            <p className="text-xs text-ink-gray">No comments yet.</p>
          ) : (
            <div className="max-h-60 space-y-2 overflow-y-auto">
              {comments.map((c) => (
                <div
                  key={c.id}
                  className="flex items-start justify-between gap-2 rounded-k-chip border border-surface-border bg-surface-base p-2.5 text-xs"
                >
                  <div>
                    <span className="font-bold text-ink-primary">{c.user_name}: </span>
                    <span className="text-ink-secondary">{c.comment_text}</span>
                  </div>
                  {c.user_id === user?.id ? (
                    <button
                      type="button"
                      onClick={() => void handleDeleteComment(c.id)}
                      className="text-ink-muted hover:text-status-danger"
                      aria-label="Delete comment"
                    >
                      <Trash2 size={13} />
                    </button>
                  ) : null}
                </div>
              ))}
            </div>
          )}

          <form onSubmit={handlePostComment} className="flex items-end gap-2">
            <div className="flex-1">
              <KinetraInput
                label="Add Comment"
                placeholder="Write encouragement..."
                value={newComment}
                onChange={(e) => setNewComment(e.target.value)}
              />
            </div>
            <KinetraButton
              type="submit"
              size="md"
              loading={postingComment}
              leftIcon={<Send size={14} />}
            >
              Post
            </KinetraButton>
          </form>
        </div>
      </ModalDialog>

      {/* CREATE CLUB MODAL */}
      <ModalDialog
        open={createClubOpen}
        onClose={() => setCreateClubOpen(false)}
        title="Create Athletic Club"
        eyebrow="club_create.php"
      >
        <form onSubmit={handleCreateClub} className="space-y-3.5">
          <KinetraInput
            label="Club Name"
            placeholder="Victoria Park Runners"
            value={clubName}
            onChange={(e) => setClubName(e.target.value)}
          />
          <KinetraTextarea
            label="Description"
            rows={3}
            value={clubDesc}
            onChange={(e) => setClubDesc(e.target.value)}
          />
          <div className="grid grid-cols-2 gap-3">
            <KinetraSelect
              label="Category"
              value={clubCat}
              onChange={(e) => setClubCat(e.target.value)}
              options={CLUB_CATEGORIES.filter((c) => c !== 'All').map((c) => ({
                value: c,
                label: c,
              }))}
            />
            <KinetraSelect
              label="Visibility"
              value={clubVis}
              onChange={(e) => setClubVis(e.target.value)}
              options={[
                { value: 'public', label: 'Public' },
                { value: 'private', label: 'Private' },
              ]}
            />
          </div>
          <KinetraInput
            label="City / Location (optional)"
            placeholder="Chennai, India"
            value={clubLocation}
            onChange={(e) => setClubLocation(e.target.value)}
          />
          <KinetraInput
            label="Cover Image URL (optional)"
            placeholder="https://example.com/club.jpg"
            value={clubImageUrl}
            onChange={(e) => setClubImageUrl(e.target.value)}
          />
          <div className="flex justify-end gap-2 pt-2">
            <KinetraButton variant="outline" onClick={() => setCreateClubOpen(false)}>
              Cancel
            </KinetraButton>
            <KinetraButton type="submit" loading={creatingClub}>
              Create Club
            </KinetraButton>
          </div>
        </form>
      </ModalDialog>

      <ConfirmDialog
        open={reportShareId !== null}
        onClose={() => setReportShareId(null)}
        onConfirm={() => {
          const target = reportShareId;
          setReportShareId(null);
          if (target !== null) {
            void handleReportShare(target);
          }
        }}
        title="Report community post?"
        description="Submit this shared activity for community moderation review."
        confirmLabel="Submit Report"
        tone="danger"
      />
    </div>
  );
}
