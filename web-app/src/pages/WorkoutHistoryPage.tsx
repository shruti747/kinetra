import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bike, ChevronDown, ChevronUp, Play, RefreshCw, Search, Share2, Sparkles } from 'lucide-react';
import {
  DataTable,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
  KinetraSelect,
  KinetraTextarea,
  ModalDialog,
  type DataTableColumn,
} from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { ROUTE_PATHS } from '../routes/routePaths';
import {
  activityService,
  communityService,
  normalizeAxiosError,
} from '../services';
import type { BackendActivityDto, ClubDto } from '../types/api';
import { envConfig } from '../utils/env';
import {
  computeAveragePace,
  formatDateShort,
  formatDistanceKm,
  formatDurationSeconds,
} from '../utils/formatters';

const CYCLING_DEMO_DISTANCE_KM = 12.5;
const CYCLING_DEMO_DURATION_SECONDS = 42 * 60;
const CYCLING_DEMO_SPEED_KMH = Number(
  (CYCLING_DEMO_DISTANCE_KM / (CYCLING_DEMO_DURATION_SECONDS / 3600)).toFixed(1),
);
const CYCLING_DEMO_PACE = computeAveragePace(
  CYCLING_DEMO_DISTANCE_KM,
  CYCLING_DEMO_DURATION_SECONDS,
);

export function WorkoutHistoryPage() {
  useDocumentTitle(`Workout History — ${envConfig.appName}`);
  const toast = useToast();

  const [activities, setActivities] = useState<BackendActivityDto[]>([]);
  const [myClubs, setMyClubs] = useState<ClubDto[]>([]);
  const [page, setPage] = useState(1);
  const [sportFilter, setSportFilter] = useState('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [demoExpanded, setDemoExpanded] = useState(false);

  // Share Modal State
  const [shareTarget, setShareTarget] = useState<BackendActivityDto | null>(null);
  const [visibility, setVisibility] = useState<'public' | 'friends' | 'club' | 'private'>('public');
  const [selectedClubId, setSelectedClubId] = useState<string>('');
  const [caption, setCaption] = useState('');
  const [isSharing, setIsSharing] = useState(false);

  const loadHistory = useCallback(async () => {
    setIsLoading(true);
    setErrorMsg(null);
    const [actRes, clubRes] = await Promise.allSettled([
      activityService.getMyActivities({ page, limit: 25 }),
      communityService.getClubs({ tab: 'my', page: 1, limit: 25 }),
    ]);

    if (actRes.status === 'fulfilled') {
      setActivities(actRes.value.activities ?? []);
    } else {
      setErrorMsg(normalizeAxiosError(actRes.reason).message);
    }

    if (clubRes.status === 'fulfilled') {
      setMyClubs(clubRes.value.clubs ?? []);
    }

    setIsLoading(false);
  }, [page]);

  useEffect(() => {
    void loadHistory();
  }, [loadHistory]);

  const filtered = useMemo(() => {
    return activities.filter((a) => {
      if (sportFilter !== 'all' && a.activity_type.toLowerCase() !== sportFilter) {
        return false;
      }
      const q = searchQuery.trim().toLowerCase();
      if (!q) return true;
      return (
        a.activity_type.toLowerCase().includes(q) ||
        (a.device_provider ?? '').toLowerCase().includes(q) ||
        a.source.toLowerCase().includes(q)
      );
    });
  }, [activities, searchQuery, sportFilter]);

  const handleShareSubmit = async () => {
    if (!shareTarget) return;
    setIsSharing(true);
    try {
      await communityService.shareActivity({
        action: 'share',
        activity_id: shareTarget.id,
        visibility,
        club_id:
          visibility === 'club' && selectedClubId
            ? Number(selectedClubId)
            : null,
        caption: caption.trim(),
      });
      toast.success('Shared to Community', 'Your activity is now visible.');
      setShareTarget(null);
      setCaption('');
      void loadHistory();
    } catch (err) {
      toast.error('Share Failed', normalizeAxiosError(err).message);
    } finally {
      setIsSharing(false);
    }
  };

  const columns: DataTableColumn<BackendActivityDto>[] = [
    {
      key: 'activity_type',
      header: 'Session',
      sortValue: (r) => r.activity_type,
      render: (r) => (
        <div>
          <div className="font-semibold capitalize text-ink-primary">
            {r.activity_type}
          </div>
          <div className="text-xs text-ink-muted">
            {formatDateShort(r.activity_date)} · {r.device_provider ?? r.source}
          </div>
        </div>
      ),
    },
    {
      key: 'distance_km',
      header: 'Distance',
      align: 'right',
      numeric: true,
      sortValue: (r) => Number(r.distance_km),
      render: (r) => `${formatDistanceKm(Number(r.distance_km))} km`,
    },
    {
      key: 'duration_seconds',
      header: 'Duration',
      align: 'right',
      numeric: true,
      sortValue: (r) => Number(r.duration_seconds),
      render: (r) => formatDurationSeconds(Number(r.duration_seconds)),
    },
    {
      key: 'average_pace',
      header: 'Pace',
      align: 'right',
      numeric: true,
      render: (r) => r.average_pace || '—',
    },
    {
      key: 'verification_status',
      header: 'Status',
      render: (r) => (
        <KinetraBadge
          size="sm"
          tone={r.verification_status === 'verified' ? 'success' : 'neutral'}
        >
          {r.verification_status}
        </KinetraBadge>
      ),
    },
    {
      key: 'share',
      header: 'Community',
      align: 'right',
      render: (r) => (
        <KinetraButton
          size="sm"
          variant={r.share_id ? 'secondary' : 'outline'}
          leftIcon={<Share2 size={13} />}
          onClick={(e) => {
            e.stopPropagation();
            setShareTarget(r);
          }}
        >
          {r.share_id ? `Shared (${r.shared_visibility})` : 'Share'}
        </KinetraButton>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <KinetraCard padding="md">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="flex flex-wrap items-end gap-3 flex-1">
            <div className="w-56">
              <KinetraInput
                label="Search"
                placeholder="Sport or device..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                leadingIcon={<Search size={14} />}
              />
            </div>
            <div className="w-40">
              <KinetraSelect
                label="Sport"
                value={sportFilter}
                onChange={(e) => setSportFilter(e.target.value)}
                options={[
                  { value: 'all', label: 'All Sports' },
                  { value: 'running', label: 'Running' },
                  { value: 'cycling', label: 'Cycling' },
                  { value: 'walking', label: 'Walking' },
                  { value: 'swimming', label: 'Swimming' },
                ]}
              />
            </div>
          </div>

          <div className="flex flex-wrap gap-2">
            <KinetraButton
              size="sm"
              variant="outline"
              leftIcon={<RefreshCw size={14} />}
              onClick={() => void loadHistory()}
            >
              Refresh
            </KinetraButton>
            <Link to={ROUTE_PATHS.LIVE_TRACKING}>
              <KinetraButton size="sm" leftIcon={<Play size={14} />}>
                New Activity
              </KinetraButton>
            </Link>
          </div>
        </div>
      </KinetraCard>

      {errorMsg ? (
        <KinetraBanner
          tone="error"
          action={
            <KinetraButton size="sm" variant="outline" onClick={() => void loadHistory()}>
              Retry
            </KinetraButton>
          }
        >
          {errorMsg}
        </KinetraBanner>
      ) : null}

      <DataTable
        columns={columns}
        data={filtered}
        rowKey={(r) => r.id}
        isLoading={isLoading}
        emptyTitle="No activities found"
        emptyDescription="Record or sync a workout to populate your workout ledger."
        emptyAction={
          <Link to={ROUTE_PATHS.LIVE_TRACKING}>
            <KinetraButton size="sm" leftIcon={<Play size={14} />}>
              Start Tracking
            </KinetraButton>
          </Link>
        }
      />

      <div className="flex items-center justify-between text-xs text-ink-gray">
        <span>Page {page}</span>
        <div className="flex gap-2">
          <KinetraButton
            size="sm"
            variant="outline"
            disabled={page <= 1}
            onClick={() => setPage((p) => Math.max(1, p - 1))}
          >
            Previous
          </KinetraButton>
          <KinetraButton
            size="sm"
            variant="outline"
            disabled={activities.length < 25}
            onClick={() => setPage((p) => p + 1)}
          >
            Next
          </KinetraButton>
        </div>
      </div>

      {/* Clearly Separated Cycling Demo Preview (Never saved to DB or counted in real metrics) */}
      <KinetraCard
        padding="lg"
        className="border-brand-primary/35 bg-surface-card/90 space-y-4"
      >
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="flex items-start gap-3">
            <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl border border-brand-primary/35 bg-brand-primary/15 text-brand-primary">
              <Bike size={20} />
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-base font-bold text-ink-primary">
                  Cycling Demo Preview
                </span>
                <KinetraBadge size="sm" tone="warning">
                  DEMO DATA – NOT A REAL WORKOUT
                </KinetraBadge>
              </div>
              <p className="mt-0.5 text-xs text-ink-muted">
                Sport: Cycling · Date: Demonstration Date (Sample Activity) · Not verified or stored in MySQL
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <Link to={ROUTE_PATHS.AI_COACH}>
              <KinetraButton
                size="sm"
                variant="outline"
                leftIcon={<Sparkles size={13} />}
              >
                Cycling Demo Analysis
              </KinetraButton>
            </Link>
            <KinetraButton
              size="sm"
              variant="secondary"
              leftIcon={
                demoExpanded ? <ChevronUp size={14} /> : <ChevronDown size={14} />
              }
              onClick={() => setDemoExpanded((prev) => !prev)}
            >
              {demoExpanded ? 'Hide Details' : 'Expand Demo'}
            </KinetraButton>
          </div>
        </div>

        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="rounded-k-chip border border-surface-border bg-surface-elevated/60 px-3.5 py-2.5">
            <div className="text-[11px] uppercase tracking-wider text-ink-muted">
              Distance
            </div>
            <div className="mt-0.5 text-lg font-extrabold text-ink-primary k-tabular">
              {CYCLING_DEMO_DISTANCE_KM.toFixed(1)} km
            </div>
          </div>
          <div className="rounded-k-chip border border-surface-border bg-surface-elevated/60 px-3.5 py-2.5">
            <div className="text-[11px] uppercase tracking-wider text-ink-muted">
              Duration
            </div>
            <div className="mt-0.5 text-lg font-extrabold text-ink-primary k-tabular">
              42 minutes ({formatDurationSeconds(CYCLING_DEMO_DURATION_SECONDS)})
            </div>
          </div>
          <div className="rounded-k-chip border border-surface-border bg-surface-elevated/60 px-3.5 py-2.5">
            <div className="text-[11px] uppercase tracking-wider text-ink-muted">
              Average Speed
            </div>
            <div className="mt-0.5 text-lg font-extrabold text-ink-primary k-tabular">
              {CYCLING_DEMO_SPEED_KMH.toFixed(1)} km/h
            </div>
          </div>
          <div className="rounded-k-chip border border-surface-border bg-surface-elevated/60 px-3.5 py-2.5">
            <div className="text-[11px] uppercase tracking-wider text-ink-muted">
              Average Pace
            </div>
            <div className="mt-0.5 text-lg font-extrabold text-ink-primary k-tabular">
              {CYCLING_DEMO_PACE}
            </div>
          </div>
        </div>

        {demoExpanded ? (
          <div className="rounded-k-chip border border-brand-primary/25 bg-brand-tint/40 p-4 text-xs text-ink-secondary space-y-2">
            <div className="font-bold text-ink-primary">
              Illustrative Cycling Session Details (Demo Only)
            </div>
            <p>
              • <strong>Activity Type:</strong> Outdoor Cycling (12.5 km in 42 minutes, consistent 17.9 km/h cruising speed, {CYCLING_DEMO_PACE} average pace).
            </p>
            <p>
              • <strong>Data Isolation:</strong> This preview exists solely for presentation purposes. It is never written to <code>kinetra_db.activities</code>, never marked as verified, and never counted toward your real distance, steps, goals, achievements, or real AI Fitness Insights.
            </p>
          </div>
        ) : null}
      </KinetraCard>

      <ModalDialog
        open={Boolean(shareTarget)}
        onClose={() => setShareTarget(null)}
        eyebrow="activity_share.php"
        title="Share Workout to Community"
        description={
          shareTarget
            ? `${shareTarget.activity_type} · ${formatDistanceKm(Number(shareTarget.distance_km))} km`
            : ''
        }
        footer={
          <>
            <KinetraButton variant="outline" onClick={() => setShareTarget(null)}>
              Cancel
            </KinetraButton>
            <KinetraButton
              loading={isSharing}
              onClick={() => void handleShareSubmit()}
            >
              Share Activity
            </KinetraButton>
          </>
        }
      >
        <div className="space-y-4">
          <KinetraSelect
            label="Visibility"
            value={visibility}
            onChange={(e) =>
              setVisibility(e.target.value as 'public' | 'friends' | 'club' | 'private')
            }
            options={[
              { value: 'public', label: 'Public Community' },
              { value: 'friends', label: 'Followers & Friends' },
              { value: 'club', label: 'Specific Club' },
              { value: 'private', label: 'Only Me' },
            ]}
          />

          {visibility === 'club' ? (
            <KinetraSelect
              label="Target Club"
              value={selectedClubId}
              onChange={(e) => setSelectedClubId(e.target.value)}
              options={[
                { value: '', label: 'Select a club...' },
                ...myClubs.map((c) => ({ value: String(c.id), label: c.name })),
              ]}
            />
          ) : null}

          <KinetraTextarea
            label="Caption (optional)"
            rows={3}
            placeholder="Morning tempo effort..."
            value={caption}
            onChange={(e) => setCaption(e.target.value)}
          />
        </div>
      </ModalDialog>
    </div>
  );
}
