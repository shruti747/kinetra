import { useCallback, useEffect, useMemo, useState } from 'react';
import { Award, Bike, Flame, Footprints, RefreshCw, Sparkles, Target } from 'lucide-react';
import { ActivityBarChart } from '../components/ActivityBarChart';
import {
  EmptyState,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  MetricCard,
  MetricCardSkeleton,
  ProgressTrack,
} from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { activityService, normalizeAxiosError } from '../services';
import type {
  ActivitySummaryDto,
  AiFitnessAnalysisDto,
  AiHistoryItemDto,
  BackendActivityDto,
  CyclingDemoDto,
} from '../types/api';
import { envConfig } from '../utils/env';
import {
  computeAveragePace,
  formatDateShort,
  formatDistanceKm,
  formatDurationSeconds,
} from '../utils/formatters';

function useRealActivitiesSummary() {
  const [activities, setActivities] = useState<BackendActivityDto[]>([]);
  const [summary, setSummary] = useState<ActivitySummaryDto | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const load = useCallback(async () => {
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await activityService.getMyActivities({ page: 1, limit: 50 });
      setActivities(res.activities ?? []);
      setSummary(res.summary ?? null);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const metrics = useMemo(() => {
    const totalKm =
      summary?.total_distance_km ??
      activities.reduce((s, a) => s + Number(a.distance_km || 0), 0);
    const totalSec =
      summary?.total_duration_seconds ??
      activities.reduce((s, a) => s + Number(a.duration_seconds || 0), 0);
    const workoutsCount = summary?.total_activities ?? activities.length;
    return {
      totalKm,
      totalSec,
      workoutsCount,
      weeklyKm: summary?.weekly_distance_km ?? totalKm,
      monthlyKm: summary?.monthly_distance_km ?? totalKm,
      longestDistanceKm: summary?.longest_distance_km ?? 0,
      longestDurationSec: summary?.longest_duration_seconds ?? 0,
      avgPace: computeAveragePace(totalKm, totalSec),
    };
  }, [activities, summary]);

  return { activities, metrics, isLoading, errorMsg, reload: load };
}

export function MyGoalsPage() {
  useDocumentTitle(`My Goals — ${envConfig.appName}`);
  const { activities, metrics, isLoading, errorMsg, reload } =
    useRealActivitiesSummary();
  const [weeklyTargetKm, setWeeklyTargetKm] = useState(30);

  const chartPoints = useMemo(
    () =>
      [...activities]
        .slice(0, 7)
        .reverse()
        .map((a) => ({
          id: a.id,
          label: formatDateShort(a.activity_date).replace(/ \d{4}$/, ''),
          value: Number(a.distance_km || 0),
          sublabel: a.activity_type,
        })),
    [activities],
  );

  return (
    <div className="space-y-6">
      <KinetraBanner
        tone="warning"
        title="Local Goal Target Preview"
        action={
          <KinetraButton size="sm" variant="outline" leftIcon={<RefreshCw size={14} />} onClick={() => void reload()}>
            Refresh
          </KinetraButton>
        }
      >
        Progress metrics are computed from your real <code>activities_get.php</code> records. No dedicated goals table or PHP API endpoint exists in <code>kinetra-backend/api/</code> for persisting custom goal targets.
      </KinetraBanner>

      {errorMsg ? <KinetraBanner tone="error">{errorMsg}</KinetraBanner> : null}

      {isLoading ? (
        <div className="grid gap-4 sm:grid-cols-3">
          <MetricCardSkeleton />
          <MetricCardSkeleton />
          <MetricCardSkeleton />
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-3">
          <MetricCard
            label="Logged Distance"
            value={formatDistanceKm(metrics.totalKm)}
            unit="km"
            icon={<Target size={16} />}
          />
          <MetricCard
            label="Active Time"
            value={formatDurationSeconds(metrics.totalSec)}
            icon={<Flame size={16} />}
          />
          <MetricCard
            label="Sessions"
            value={metrics.workoutsCount}
            subtext={`Avg pace ${metrics.avgPace} /km`}
          />
        </div>
      )}

      <KinetraCard padding="lg" className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <div className="k-eyebrow">Target Comparison</div>
            <h3 className="text-base font-bold text-ink-primary">
              Distance Target ({weeklyTargetKm} km)
            </h3>
          </div>
          <div className="flex gap-1.5">
            {[20, 30, 50, 100].map((target) => (
              <KinetraButton
                key={target}
                size="sm"
                variant={weeklyTargetKm === target ? 'primary' : 'outline'}
                onClick={() => setWeeklyTargetKm(target)}
              >
                {target} km
              </KinetraButton>
            ))}
          </div>
        </div>

        <ProgressTrack value={metrics.weeklyKm} max={weeklyTargetKm} height={8} />
        <div className="text-xs text-ink-gray">
          {formatDistanceKm(metrics.weeklyKm)} / {weeklyTargetKm} km completed in the last 7 days ({formatDistanceKm(metrics.monthlyKm)} km in 30 days).
        </div>
      </KinetraCard>

      <KinetraCard padding="lg" className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <div className="k-eyebrow">Distance Trend</div>
            <h3 className="text-base font-bold text-ink-primary">
              Recent Activity Progress &amp; Personal Records
            </h3>
          </div>
          {metrics.longestDistanceKm > 0 ? (
            <KinetraBadge tone="success">
              PR: {formatDistanceKm(metrics.longestDistanceKm)} km ·{' '}
              {formatDurationSeconds(metrics.longestDurationSec)}
            </KinetraBadge>
          ) : (
            <KinetraBadge tone="neutral">No PRs recorded yet</KinetraBadge>
          )}
        </div>

        {chartPoints.length === 0 ? (
          <EmptyState
            title="No recorded activities yet"
            description="Complete a Walking, Running, or Cycling workout in KINETRA to see real distance trends and personal records."
          />
        ) : (
          <ActivityBarChart points={chartPoints} unit="km" />
        )}
      </KinetraCard>
    </div>
  );
}

export function AchievementsPage() {
  useDocumentTitle(`Achievements — ${envConfig.appName}`);
  const { metrics, isLoading, errorMsg, reload } = useRealActivitiesSummary();

  const milestones = [
    { title: 'First Session', target: 1, current: metrics.workoutsCount, unit: 'sessions' },
    { title: '10 km Milestone', target: 10, current: metrics.totalKm, unit: 'km' },
    { title: '50 km Endurance', target: 50, current: metrics.totalKm, unit: 'km' },
    { title: '10 Sessions Logged', target: 10, current: metrics.workoutsCount, unit: 'sessions' },
  ];

  return (
    <div className="space-y-6">
      <KinetraBanner
        tone="warning"
        title="Computed from Real Activity History"
        action={
          <KinetraButton size="sm" variant="outline" leftIcon={<RefreshCw size={14} />} onClick={() => void reload()}>
            Refresh
          </KinetraButton>
        }
      >
        Achievement progress is derived from <code>activities_get.php</code>. Dedicated achievement badge tables do not exist in the PHP backend.
      </KinetraBanner>

      {errorMsg ? <KinetraBanner tone="error">{errorMsg}</KinetraBanner> : null}

      <div className="grid gap-4 sm:grid-cols-2">
        {milestones.map((m) => {
          const unlocked = !isLoading && m.current >= m.target;
          return (
            <KinetraCard key={m.title} padding="md" className="space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Award
                    size={18}
                    className={unlocked ? 'text-brand-primary' : 'text-ink-muted'}
                  />
                  <span className="font-bold text-sm text-ink-primary">{m.title}</span>
                </div>
                <KinetraBadge tone={unlocked ? 'success' : 'neutral'} size="sm">
                  {unlocked ? 'Unlocked' : 'In Progress'}
                </KinetraBadge>
              </div>
              <ProgressTrack value={m.current} max={m.target} />
              <div className="k-tabular text-xs text-ink-gray">
                {Number(m.current).toFixed(m.unit === 'km' ? 1 : 0)} / {m.target} {m.unit}
              </div>
            </KinetraCard>
          );
        })}
      </div>
    </div>
  );
}

export function AiIntelligencePage() {
  useDocumentTitle(`KINETRA AI Fitness Intelligence — ${envConfig.appName}`);
  const [sportTab, setSportTab] = useState<'walking_real' | 'running_demo' | 'cycling_demo'>('walking_real');
  const [analysisType, setAnalysisType] = useState<'comprehensive' | 'weekly' | 'monthly'>('comprehensive');
  const [currentAnalysis, setCurrentAnalysis] = useState<AiFitnessAnalysisDto | null>(null);
  const [history, setHistory] = useState<AiHistoryItemDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [isGenerating, setIsGenerating] = useState(false);
  const [isLoadingDemo, setIsLoadingDemo] = useState(false);
  const [runningDemo, setRunningDemo] = useState<CyclingDemoDto | null>(null);
  const [cyclingDemo, setCyclingDemo] = useState<CyclingDemoDto | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loadHistory = useCallback(async () => {
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await activityService.getAiAnalysisHistory();
      if (res.latest) setCurrentAnalysis(res.latest);
      setHistory(res.history ?? []);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadHistory();
  }, [loadHistory]);

  const handleGenerateWalking = async (
    nextType: 'comprehensive' | 'weekly' | 'monthly' = analysisType,
    forceRefresh = false,
  ) => {
    setAnalysisType(nextType);
    setIsGenerating(true);
    setErrorMsg(null);
    try {
      const res = await activityService.generateAiAnalysis({
        analysis_type: nextType,
        sport_filter: 'walking',
        force_refresh: forceRefresh,
      });
      if (res.analysis) setCurrentAnalysis(res.analysis);
      if (res.history) setHistory(res.history);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsGenerating(false);
    }
  };

  const handleLoadSportDemo = async (
    sport: 'running' | 'cycling',
    nextType: 'comprehensive' | 'weekly' | 'monthly' = 'comprehensive',
  ) => {
    setSportTab(sport === 'running' ? 'running_demo' : 'cycling_demo');
    setAnalysisType(nextType);
    setErrorMsg(null);
    setIsLoadingDemo(true);
    try {
      const res =
        sport === 'running'
          ? await activityService.getRunningDemoAnalysis(nextType)
          : await activityService.getCyclingDemoAnalysis(nextType);
      if (res.demo) {
        if (sport === 'running') setRunningDemo(res.demo);
        else setCyclingDemo(res.demo);
      } else {
        setErrorMsg(res.message || 'Unable to load sport demo analysis.');
      }
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoadingDemo(false);
    }
  };

  const activeDemo =
    sportTab === 'running_demo'
      ? runningDemo
      : sportTab === 'cycling_demo'
        ? cyclingDemo
        : null;

  return (
    <div className="space-y-6">
      <KinetraCard padding="lg" className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <div className="k-eyebrow">Python · Local Fitness Analytics · Machine Learning</div>
            <h2 className="text-xl font-extrabold text-ink-primary flex items-center gap-2">
              <Sparkles size={18} className="text-brand-primary" />
              KINETRA AI FITNESS INTELLIGENCE
            </h2>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <KinetraBadge tone={sportTab === 'walking_real' ? 'success' : 'warning'}>
              {sportTab === 'walking_real'
                ? 'REAL USER DATA'
                : sportTab === 'running_demo'
                  ? 'RUNNING DEMO ANALYSIS – ILLUSTRATIVE DATA'
                  : 'CYCLING DEMO ANALYSIS – ILLUSTRATIVE DATA'}
            </KinetraBadge>
          </div>
        </div>

        {/* 3 Sport Experience Tabs */}
        <div className="flex flex-wrap gap-2 border-t border-surface-border pt-3">
          <KinetraButton
            size="sm"
            variant={sportTab === 'walking_real' ? 'primary' : 'outline'}
            leftIcon={<Footprints size={14} />}
            onClick={() => {
              setSportTab('walking_real');
              setErrorMsg(null);
            }}
          >
            Walking – Real Analysis
          </KinetraButton>
          <KinetraButton
            size="sm"
            variant={sportTab === 'running_demo' ? 'primary' : 'outline'}
            leftIcon={<Flame size={14} />}
            onClick={() => void handleLoadSportDemo('running', 'comprehensive')}
          >
            Running – Demo Analysis
          </KinetraButton>
          <KinetraButton
            size="sm"
            variant={sportTab === 'cycling_demo' ? 'primary' : 'outline'}
            leftIcon={<Bike size={14} />}
            onClick={() => void handleLoadSportDemo('cycling', 'comprehensive')}
          >
            Cycling – Demo Analysis
          </KinetraButton>
        </div>

        {/* Sport-specific Action Controls */}
        {sportTab === 'walking_real' ? (
          <div className="flex flex-wrap items-center gap-2">
            <KinetraButton
              size="sm"
              loading={isGenerating}
              onClick={() => void handleGenerateWalking('comprehensive', false)}
            >
              Generate Real Analysis
            </KinetraButton>
            <KinetraButton
              size="sm"
              variant={analysisType === 'weekly' ? 'secondary' : 'outline'}
              disabled={isGenerating}
              onClick={() => void handleGenerateWalking('weekly', false)}
            >
              Weekly Analysis
            </KinetraButton>
            <KinetraButton
              size="sm"
              variant={analysisType === 'monthly' ? 'secondary' : 'outline'}
              disabled={isGenerating}
              onClick={() => void handleGenerateWalking('monthly', false)}
            >
              Monthly Analysis
            </KinetraButton>
            <KinetraButton
              size="sm"
              variant="outline"
              leftIcon={<RefreshCw size={14} />}
              disabled={isGenerating}
              onClick={() => void handleGenerateWalking(analysisType, true)}
            >
              Refresh Data
            </KinetraButton>
          </div>
        ) : sportTab === 'running_demo' ? (
          <div className="flex flex-wrap items-center gap-2">
            <KinetraButton
              size="sm"
              loading={isLoadingDemo}
              onClick={() => void handleLoadSportDemo('running', 'comprehensive')}
            >
              Generate Running Demo
            </KinetraButton>
            <KinetraButton
              size="sm"
              variant={analysisType === 'weekly' ? 'secondary' : 'outline'}
              disabled={isLoadingDemo}
              onClick={() => void handleLoadSportDemo('running', 'weekly')}
            >
              Weekly Running Analysis
            </KinetraButton>
            <KinetraButton
              size="sm"
              variant={analysisType === 'monthly' ? 'secondary' : 'outline'}
              disabled={isLoadingDemo}
              onClick={() => void handleLoadSportDemo('running', 'monthly')}
            >
              Monthly Running Analysis
            </KinetraButton>
          </div>
        ) : (
          <div className="flex flex-wrap items-center gap-2">
            <KinetraButton
              size="sm"
              loading={isLoadingDemo}
              onClick={() => void handleLoadSportDemo('cycling', 'comprehensive')}
            >
              Generate Cycling Demo
            </KinetraButton>
            <KinetraButton
              size="sm"
              variant={analysisType === 'weekly' ? 'secondary' : 'outline'}
              disabled={isLoadingDemo}
              onClick={() => void handleLoadSportDemo('cycling', 'weekly')}
            >
              Weekly Cycling Analysis
            </KinetraButton>
            <KinetraButton
              size="sm"
              variant={analysisType === 'monthly' ? 'secondary' : 'outline'}
              disabled={isLoadingDemo}
              onClick={() => void handleLoadSportDemo('cycling', 'monthly')}
            >
              Monthly Cycling Analysis
            </KinetraButton>
          </div>
        )}
      </KinetraCard>

      {errorMsg ? <KinetraBanner tone="error">{errorMsg}</KinetraBanner> : null}

      {sportTab !== 'walking_real' ? (
        isLoadingDemo ? (
          <div className="grid gap-4 sm:grid-cols-2">
            <MetricCardSkeleton />
            <MetricCardSkeleton />
          </div>
        ) : activeDemo ? (
          <div className="space-y-5">
            <KinetraBanner tone="warning" title={activeDemo.demo_banner}>
              {activeDemo.demo_disclaimer} Real user workouts, Home totals, Health Connect steps, and saved AI history are completely untouched.
            </KinetraBanner>

            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
              <MetricCard
                label="Total Sample Distance"
                value={formatDistanceKm(activeDemo.overview.total_distance_km)}
                unit="km"
                subtext={`4-week ${sportTab === 'running_demo' ? 'running' : 'cycling'} demo`}
              />
              <MetricCard
                label={sportTab === 'running_demo' ? 'Total Sample Runs' : 'Total Sample Rides'}
                value={activeDemo.overview.total_sessions ?? activeDemo.overview.total_rides}
                subtext="Illustrative sessions only"
              />
              <MetricCard
                label="Total Sample Duration"
                value={formatDurationSeconds(activeDemo.overview.total_duration_seconds)}
                subtext={`Avg ${formatDurationSeconds(activeDemo.overview.average_session_duration_seconds ?? activeDemo.overview.average_ride_duration_seconds)}/session`}
              />
              <MetricCard
                label="Average Speed"
                value={activeDemo.overview.average_speed_kmh.toFixed(1)}
                unit="km/h"
                subtext={`Pace ${activeDemo.overview.average_pace}/km`}
              />
              <MetricCard
                label="Week 4 Distance"
                value={formatDistanceKm(activeDemo.overview.weekly_distance_km)}
                unit="km"
                subtext={activeDemo.analysis.model_used}
              />
            </div>

            <div className="grid gap-4 lg:grid-cols-2">
              <KinetraCard padding="md" className="space-y-2">
                <div className="k-eyebrow">Weekly Performance</div>
                <p className="text-sm text-ink-secondary leading-relaxed">
                  {activeDemo.analysis.weekly_analysis}
                </p>
              </KinetraCard>
              <KinetraCard padding="md" className="space-y-2">
                <div className="k-eyebrow">Monthly Analysis</div>
                <p className="text-sm text-ink-secondary leading-relaxed">
                  {activeDemo.analysis.monthly_analysis}
                </p>
              </KinetraCard>
            </div>

            <div className="grid gap-4 lg:grid-cols-3">
              <KinetraCard padding="md">
                <div className="k-eyebrow mb-2">Weekly Distance</div>
                <ActivityBarChart
                  points={activeDemo.weekly_breakdown.map((w, idx) => ({
                    id: idx,
                    label: w.week_label,
                    value: w.distance_km,
                    sublabel: `${w.sessions_count ?? w.rides_count} sessions`,
                  }))}
                  unit="km"
                />
              </KinetraCard>
              <KinetraCard padding="md">
                <div className="k-eyebrow mb-2">Average Speed Trend</div>
                <ActivityBarChart
                  points={activeDemo.weekly_breakdown.map((w, idx) => ({
                    id: idx,
                    label: w.week_label,
                    value: w.average_speed_kmh,
                    sublabel: 'km/h',
                  }))}
                  unit="km/h"
                />
              </KinetraCard>
              <KinetraCard padding="md">
                <div className="k-eyebrow mb-2">Session Frequency</div>
                <ActivityBarChart
                  points={activeDemo.weekly_breakdown.map((w, idx) => ({
                    id: idx,
                    label: w.week_label,
                    value: w.sessions_count ?? w.rides_count,
                    sublabel: 'sessions',
                  }))}
                  unit="sessions"
                />
              </KinetraCard>
            </div>

            <div className="grid gap-4 lg:grid-cols-2">
              <KinetraCard padding="md" className="space-y-2">
                <div className="k-eyebrow">AI Recommendations &amp; Suggested Goals</div>
                <p className="text-sm font-semibold text-ink-primary">
                  Suggested Weekly Target: {activeDemo.analysis.suggested_goals.weekly_distance_km ?? '—'} km ·{' '}
                  {activeDemo.analysis.suggested_goals.weekly_sessions_target ?? '—'} sessions/week
                </p>
                <ul className="list-disc pl-4 text-sm text-ink-secondary space-y-1">
                  {activeDemo.analysis.personalized_recommendations.map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                  {activeDemo.analysis.performance_improvements.map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                </ul>
              </KinetraCard>

              <KinetraCard padding="md" className="space-y-2">
                <div className="k-eyebrow">Areas to Improve &amp; Python ML Techniques</div>
                <ul className="list-disc pl-4 text-sm text-ink-secondary space-y-1">
                  {activeDemo.analysis.areas_to_improve.map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                  {activeDemo.analysis_techniques.map((tech) => (
                    <li key={tech}>{tech}</li>
                  ))}
                </ul>
                <p className="text-xs text-ink-muted pt-1">
                  {activeDemo.analysis.heart_rate_insights}
                </p>
              </KinetraCard>
            </div>
          </div>
        ) : null
      ) : isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2">
          <MetricCardSkeleton />
          <MetricCardSkeleton />
        </div>
      ) : !currentAnalysis ? (
        <KinetraCard>
          <EmptyState
            icon={<Sparkles size={20} />}
            title="No real walking AI analysis generated yet"
            description="Click Generate Real Analysis to analyze your real KINETRA walking activities, weekly/monthly trends, and Health Connect summaries via local Python analytics."
          />
        </KinetraCard>
      ) : (
        <div className="space-y-4">
          <KinetraBanner tone="success" title="REAL USER DATA — Authenticated Walking Analysis">
            Calculated exclusively from your real KINETRA walking activities and verified backend summaries.
          </KinetraBanner>
          <div className="grid gap-4 sm:grid-cols-3">
            <MetricCard
              label="7-Day Walking Volume"
              value={formatDistanceKm(currentAnalysis.analyzed_data_summary.total_weekly_km)}
              unit="km"
              subtext={`${currentAnalysis.analyzed_data_summary.weekly_activities_count} sessions · ${currentAnalysis.analyzed_data_summary.consistency_label}`}
            />
            <MetricCard
              label="30-Day Walking Volume"
              value={formatDistanceKm(currentAnalysis.analyzed_data_summary.total_monthly_km)}
              unit="km"
              subtext={`${currentAnalysis.analyzed_data_summary.monthly_activities_count} sessions`}
            />
            <MetricCard
              label="Data Sufficiency"
              value={currentAnalysis.data_sufficiency}
              subtext={`${currentAnalysis.model_used}${currentAnalysis.cached ? ' · cached' : ''}`}
            />
          </div>

          <div className="grid gap-4 lg:grid-cols-2">
            <KinetraCard padding="md">
              <div className="k-eyebrow mb-2">Weekly vs. Previous Week (km)</div>
              <ActivityBarChart
                points={[
                  {
                    id: 1,
                    label: 'Prev Week',
                    value: currentAnalysis.analyzed_data_summary.previous_weekly_km,
                    sublabel: 'km',
                  },
                  {
                    id: 2,
                    label: 'This Week',
                    value: currentAnalysis.analyzed_data_summary.total_weekly_km,
                    sublabel: 'km',
                  },
                ]}
                unit="km"
              />
            </KinetraCard>
            <KinetraCard padding="md">
              <div className="k-eyebrow mb-2">Monthly vs. Previous Month (km)</div>
              <ActivityBarChart
                points={[
                  {
                    id: 1,
                    label: 'Prev Month',
                    value: currentAnalysis.analyzed_data_summary.previous_monthly_km ?? currentAnalysis.analyzed_data_summary.previous_month_distance_km ?? 0,
                    sublabel: 'km',
                  },
                  {
                    id: 2,
                    label: 'This Month',
                    value: currentAnalysis.analyzed_data_summary.total_monthly_km,
                    sublabel: 'km',
                  },
                ]}
                unit="km"
              />
            </KinetraCard>
          </div>

          <div className="grid gap-4 lg:grid-cols-2">
            <KinetraCard padding="md" className="space-y-2">
              <div className="k-eyebrow">Weekly Analysis</div>
              <p className="text-sm text-ink-secondary leading-relaxed">
                {currentAnalysis.weekly_analysis}
              </p>
            </KinetraCard>
            <KinetraCard padding="md" className="space-y-2">
              <div className="k-eyebrow">Monthly Analysis</div>
              <p className="text-sm text-ink-secondary leading-relaxed">
                {currentAnalysis.monthly_analysis}
              </p>
            </KinetraCard>
            <KinetraCard padding="md" className="space-y-2">
              <div className="k-eyebrow">Performance Improvements</div>
              <ul className="list-disc pl-4 text-sm text-ink-secondary space-y-1">
                {currentAnalysis.performance_improvements.map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>
            </KinetraCard>
            <KinetraCard padding="md" className="space-y-2">
              <div className="k-eyebrow">Areas to Improve &amp; Recommendations</div>
              <ul className="list-disc pl-4 text-sm text-ink-secondary space-y-1">
                {currentAnalysis.areas_to_improve.map((item) => (
                  <li key={item}>{item}</li>
                ))}
                {currentAnalysis.personalized_recommendations.map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>
            </KinetraCard>
          </div>

          <KinetraCard padding="md" className="space-y-2">
            <div className="k-eyebrow">Suggested Goals &amp; Heart-Rate Insights</div>
            <p className="text-sm text-ink-secondary">
              Weekly Target: {currentAnalysis.suggested_goals.weekly_distance_km ?? '—'} km · Monthly Target:{' '}
              {currentAnalysis.suggested_goals.monthly_distance_km ?? '—'} km · Sessions/week:{' '}
              {currentAnalysis.suggested_goals.weekly_sessions_target ?? '—'}
            </p>
            <p className="text-xs text-ink-gray">{currentAnalysis.heart_rate_insights}</p>
            {currentAnalysis.data_limitations.length > 0 ? (
              <div className="text-xs text-ink-muted pt-1">
                Limitations: {currentAnalysis.data_limitations.join(' · ')}
              </div>
            ) : null}
          </KinetraCard>
        </div>
      )}

      {history.length > 0 ? (
        <KinetraCard padding="md" className="space-y-3">
          <div className="k-eyebrow">Previous AI Analysis History</div>
          <div className="space-y-2">
            {history.map((h) => (
              <button
                key={h.id}
                type="button"
                onClick={() => setCurrentAnalysis(h.analysis)}
                className="flex w-full items-center justify-between rounded-k-chip border border-surface-border px-3 py-2 text-left text-xs hover:border-brand-primary/40"
              >
                <span className="font-semibold capitalize text-ink-primary">
                  {h.analysis_type} · {h.analysis_period}
                </span>
                <span className="text-ink-muted">
                  {h.model_used} · {formatDateShort(h.created_at)}
                </span>
              </button>
            ))}
          </div>
        </KinetraCard>
      ) : null}
    </div>
  );
}
