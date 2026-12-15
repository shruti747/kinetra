import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Plus, RefreshCw, Trophy } from 'lucide-react';
import {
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
  ProgressTrack,
  Skeleton,
  type DataTableColumn,
} from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { ROUTE_PATHS } from '../routes/routePaths';
import { communityService, normalizeAxiosError } from '../services';
import type {
  ChallengeContributionDto,
  ChallengeDto,
  ChallengeLeaderboardEntryDto,
} from '../types/api';
import { envConfig } from '../utils/env';
import { formatDateShort, formatDistanceKm } from '../utils/formatters';

export function ChallengesPage() {
  useDocumentTitle(`Challenges — ${envConfig.appName}`);
  const toast = useToast();

  const [filter, setFilter] = useState('all');
  const [sport, setSport] = useState('All');
  const [challenges, setChallenges] = useState<ChallengeDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [sportCategory, setSportCategory] = useState('Running');
  const [goalMetric, setGoalMetric] = useState('distance_km');
  const [targetValue, setTargetValue] = useState('50');
  const [creating, setCreating] = useState(false);

  const loadChallenges = useCallback(async () => {
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await communityService.getChallenges({ filter, sport, page: 1 });
      setChallenges(res.challenges ?? []);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, [filter, sport]);

  useEffect(() => {
    void loadChallenges();
  }, [loadChallenges]);

  const handleJoinToggle = async (ch: ChallengeDto) => {
    try {
      const res = await communityService.joinOrLeaveChallenge({
        challenge_id: ch.id,
        action: ch.is_joined ? 'leave' : 'join',
      });
      toast.success(
        res.is_joined ? 'Joined Challenge' : 'Left Challenge',
        ch.title,
      );
      void loadChallenges();
    } catch (err) {
      toast.error('Action Failed', normalizeAxiosError(err).message);
    }
  };

  const handleCreateChallenge = async (e: FormEvent) => {
    e.preventDefault();
    if (title.trim().length < 3) {
      toast.error('Title required');
      return;
    }
    setCreating(true);
    try {
      await communityService.createChallenge({
        title: title.trim(),
        description: description.trim() || 'Community distance challenge',
        sport_category: sportCategory,
        challenge_type: 'individual',
        goal_metric: goalMetric,
        target_value: Number(targetValue) || 25,
        duration_days: 30,
      });
      toast.success('Challenge Created');
      setCreateOpen(false);
      setTitle('');
      setDescription('');
      void loadChallenges();
    } catch (err) {
      toast.error('Create Failed', normalizeAxiosError(err).message);
    } finally {
      setCreating(false);
    }
  };

  return (
    <div className="space-y-6">
      <KinetraCard padding="md">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="flex flex-wrap items-end gap-3">
            <div className="flex gap-1.5">
              {[
                ['all', 'All'],
                ['joined', 'Joined'],
                ['open', 'Open'],
              ].map(([val, label]) => (
                <KinetraButton
                  key={val}
                  size="sm"
                  variant={filter === val ? 'primary' : 'outline'}
                  onClick={() => setFilter(val)}
                >
                  {label}
                </KinetraButton>
              ))}
            </div>
            <div className="w-40">
              <KinetraSelect
                label="Sport"
                value={sport}
                onChange={(e) => setSport(e.target.value)}
                options={[
                  { value: 'All', label: 'All Sports' },
                  { value: 'Running', label: 'Running' },
                  { value: 'Cycling', label: 'Cycling' },
                  { value: 'Walking', label: 'Walking' },
                ]}
              />
            </div>
          </div>

          <div className="flex gap-2">
            <KinetraButton
              size="sm"
              variant="outline"
              leftIcon={<RefreshCw size={14} />}
              onClick={() => void loadChallenges()}
            >
              Refresh
            </KinetraButton>
            <KinetraButton
              size="sm"
              leftIcon={<Plus size={14} />}
              onClick={() => setCreateOpen(true)}
            >
              Create Challenge
            </KinetraButton>
          </div>
        </div>
      </KinetraCard>

      {errorMsg ? (
        <KinetraBanner
          tone="error"
          action={
            <KinetraButton size="sm" variant="outline" onClick={() => void loadChallenges()}>
              Retry
            </KinetraButton>
          }
        >
          {errorMsg}
        </KinetraBanner>
      ) : null}

      {isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <Skeleton className="h-48 w-full" />
          <Skeleton className="h-48 w-full" />
        </div>
      ) : challenges.length === 0 ? (
        <KinetraCard>
          <EmptyState
            icon={<Trophy size={20} />}
            title="No challenges found"
            description="Create a challenge or adjust your filters."
          />
        </KinetraCard>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {challenges.map((ch) => (
            <KinetraCard
              key={ch.id}
              padding="md"
              className="flex flex-col justify-between gap-4 transition-colors duration-150 hover:border-brand-primary/40"
            >
              <div className="space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <KinetraBadge size="sm" tone="brand">
                    {ch.sport_category}
                  </KinetraBadge>
                  <KinetraBadge size="sm" tone="neutral">
                    {ch.participant_count} joined
                  </KinetraBadge>
                </div>
                <h3 className="text-base font-bold text-ink-primary">{ch.title}</h3>
                <p className="text-xs text-ink-gray line-clamp-2">{ch.description}</p>
                <div className="pt-1 space-y-1">
                  <div className="flex justify-between text-[11px] font-semibold">
                    <span className="text-ink-gray">Progress</span>
                    <span className="k-tabular text-brand-primary">
                      {Number(ch.my_progress).toFixed(1)} / {Number(ch.target_value)}
                    </span>
                  </div>
                  <ProgressTrack
                    value={Number(ch.my_progress)}
                    max={Number(ch.target_value)}
                  />
                </div>
              </div>

              <div className="flex gap-2 border-t border-surface-subtle pt-3">
                <Link to={`/community/challenges/${ch.id}`} className="flex-1">
                  <KinetraButton size="sm" variant="outline" fullWidth>
                    Leaderboard
                  </KinetraButton>
                </Link>
                <KinetraButton
                  size="sm"
                  variant={ch.is_joined ? 'secondary' : 'primary'}
                  onClick={() => void handleJoinToggle(ch)}
                >
                  {ch.is_joined ? 'Leave' : 'Join'}
                </KinetraButton>
              </div>
            </KinetraCard>
          ))}
        </div>
      )}

      <ModalDialog
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Create Challenge"
        eyebrow="challenge_create.php"
      >
        <form onSubmit={handleCreateChallenge} className="space-y-3.5">
          <KinetraInput
            label="Challenge Title"
            placeholder="December 50K"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
          <KinetraTextarea
            label="Description"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
          <div className="grid grid-cols-3 gap-2.5">
            <KinetraSelect
              label="Sport"
              value={sportCategory}
              onChange={(e) => setSportCategory(e.target.value)}
              options={[
                { value: 'Running', label: 'Running' },
                { value: 'Cycling', label: 'Cycling' },
                { value: 'Walking', label: 'Walking' },
              ]}
            />
            <KinetraSelect
              label="Metric"
              value={goalMetric}
              onChange={(e) => setGoalMetric(e.target.value)}
              options={[
                { value: 'distance_km', label: 'Distance (km)' },
                { value: 'workouts_count', label: 'Workouts' },
                { value: 'active_minutes', label: 'Minutes' },
              ]}
            />
            <KinetraInput
              label="Target"
              type="number"
              min="1"
              value={targetValue}
              onChange={(e) => setTargetValue(e.target.value)}
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <KinetraButton variant="outline" onClick={() => setCreateOpen(false)}>
              Cancel
            </KinetraButton>
            <KinetraButton type="submit" loading={creating}>
              Create
            </KinetraButton>
          </div>
        </form>
      </ModalDialog>
    </div>
  );
}

export function ChallengeDetailsPage() {
  const { challengeId } = useParams<{ challengeId: string }>();
  const toast = useToast();

  const [challenge, setChallenge] = useState<ChallengeDto | null>(null);
  const [leaderboard, setLeaderboard] = useState<ChallengeLeaderboardEntryDto[]>([]);
  const [contributions, setContributions] = useState<ChallengeContributionDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useDocumentTitle(`${challenge?.title ?? 'Challenge'} — ${envConfig.appName}`);

  const load = useCallback(async () => {
    const id = Number(challengeId);
    if (!id) return;
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await communityService.getChallengeDetails(id);
      setChallenge(res.challenge ?? null);
      setLeaderboard(res.leaderboard ?? []);
      setContributions(res.my_contributions ?? []);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, [challengeId]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleToggleJoin = async () => {
    if (!challenge) return;
    try {
      await communityService.joinOrLeaveChallenge({
        challenge_id: challenge.id,
        action: challenge.is_joined ? 'leave' : 'join',
      });
      toast.success(challenge.is_joined ? 'Left Challenge' : 'Joined Challenge');
      void load();
    } catch (err) {
      toast.error('Action Failed', normalizeAxiosError(err).message);
    }
  };

  if (isLoading) return <Skeleton className="h-56 w-full" />;
  if (errorMsg) return <KinetraBanner tone="error">{errorMsg}</KinetraBanner>;
  if (!challenge) {
    return (
      <KinetraCard>
        <EmptyState title="Challenge not found" />
      </KinetraCard>
    );
  }

  const lbCols: DataTableColumn<ChallengeLeaderboardEntryDto>[] = [
    { key: 'rank', header: 'Rank', numeric: true, render: (r) => `#${r.rank}` },
    { key: 'name', header: 'Athlete', render: (r) => r.user_name },
    {
      key: 'progress',
      header: 'Progress',
      align: 'right',
      numeric: true,
      render: (r) => Number(r.progress).toFixed(1),
    },
    {
      key: 'done',
      header: 'Status',
      render: (r) => (
        <KinetraBadge size="sm" tone={r.is_completed ? 'success' : 'neutral'}>
          {r.is_completed ? 'Completed' : 'Active'}
        </KinetraBadge>
      ),
    },
  ];

  const contribCols: DataTableColumn<ChallengeContributionDto>[] = [
    { key: 'type', header: 'Activity', render: (r) => r.activity_type },
    {
      key: 'dist',
      header: 'Distance',
      align: 'right',
      numeric: true,
      render: (r) => `${formatDistanceKm(Number(r.distance_km))} km`,
    },
    {
      key: 'contrib',
      header: 'Contributed',
      align: 'right',
      numeric: true,
      render: (r) => Number(r.contributed_value).toFixed(1),
    },
    { key: 'date', header: 'Date', render: (r) => formatDateShort(r.activity_date) },
  ];

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <Link to={ROUTE_PATHS.CHALLENGES}>
          <KinetraButton variant="ghost" size="sm" leftIcon={<ArrowLeft size={14} />}>
            All Challenges
          </KinetraButton>
        </Link>
        <KinetraButton
          size="sm"
          variant={challenge.is_joined ? 'secondary' : 'primary'}
          onClick={() => void handleToggleJoin()}
        >
          {challenge.is_joined ? 'Leave Challenge' : 'Join Challenge'}
        </KinetraButton>
      </div>

      <KinetraCard padding="lg" className="space-y-3">
        <div className="flex flex-wrap gap-2">
          <KinetraBadge tone="brand">{challenge.sport_category}</KinetraBadge>
          <KinetraBadge tone="neutral">{challenge.days_remaining} days remaining</KinetraBadge>
        </div>
        <h2 className="text-2xl font-extrabold text-ink-primary">{challenge.title}</h2>
        <p className="text-sm text-ink-secondary">{challenge.description}</p>
        <ProgressTrack
          value={Number(challenge.my_progress)}
          max={Number(challenge.target_value)}
          height={8}
        />
        <div className="k-tabular text-xs font-semibold text-ink-gray">
          Your progress: {Number(challenge.my_progress).toFixed(1)} / {Number(challenge.target_value)} ({challenge.goal_metric})
        </div>
      </KinetraCard>

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="space-y-3">
          <h3 className="text-base font-bold text-ink-primary">
            Standings ({leaderboard.length})
          </h3>
          <DataTable
            columns={lbCols}
            data={leaderboard}
            rowKey={(r) => r.user_id}
            emptyTitle="No participants yet"
          />
        </div>

        <div className="space-y-3">
          <h3 className="text-base font-bold text-ink-primary">
            My Contributions ({contributions.length})
          </h3>
          <DataTable
            columns={contribCols}
            data={contributions}
            rowKey={(r) => r.activity_id}
            emptyTitle="No recorded contributions yet"
          />
        </div>
      </div>
    </div>
  );
}
