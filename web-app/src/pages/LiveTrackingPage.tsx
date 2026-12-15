import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  CheckCircle2,
  MapPin,
  Pause,
  Play,
  RotateCcw,
  Save,
  Timer,
} from 'lucide-react';
import {
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
  KinetraSelect,
  MetricCard,
  SectionHeader,
} from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { ROUTE_PATHS } from '../routes/routePaths';
import { activityService, normalizeAxiosError } from '../services';
import { envConfig } from '../utils/env';
import {
  computeAveragePace,
  formatDistanceKm,
  formatDurationSeconds,
} from '../utils/formatters';

function haversineMeters(
  lat1: number,
  lon1: number,
  lat2: number,
  lon2: number,
): number {
  const R = 6371000;
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
  return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

export function LiveTrackingPage() {
  useDocumentTitle(`Live Activity Tracking — ${envConfig.appName}`);
  const toast = useToast();

  // Live Timer + Optional Browser Geolocation State
  const [activityType, setActivityType] = useState('running');
  const [isRunning, setIsRunning] = useState(false);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [gpsDistanceMeters, setGpsDistanceMeters] = useState(0);
  const [gpsStatus, setGpsStatus] = useState<string>('Idle');
  const [startedAtIso, setStartedAtIso] = useState<string | null>(null);
  const lastCoordRef = useRef<{ lat: number; lon: number } | null>(null);
  const watchIdRef = useRef<number | null>(null);

  // Sync / Manual Log State
  const [manualDistanceKm, setManualDistanceKm] = useState('5.0');
  const [manualMinutes, setManualMinutes] = useState('28');
  const [heartRate, setHeartRate] = useState('');
  const [calories, setCalories] = useState('');
  const [isSyncing, setIsSyncing] = useState(false);
  const [syncError, setSyncError] = useState<string | null>(null);
  const [syncedActivityId, setSyncedActivityId] = useState<number | null>(null);
  const [completedChallenges, setCompletedChallenges] = useState<string[]>([]);

  useEffect(() => {
    if (!isRunning) return;
    const timer = window.setInterval(() => {
      setElapsedSeconds((prev) => prev + 1);
    }, 1000);
    return () => window.clearInterval(timer);
  }, [isRunning]);

  useEffect(() => {
    return () => {
      if (watchIdRef.current !== null && 'geolocation' in navigator) {
        navigator.geolocation.clearWatch(watchIdRef.current);
      }
    };
  }, []);

  const startLiveSession = () => {
    setSyncError(null);
    setSyncedActivityId(null);
    if (!startedAtIso) {
      setStartedAtIso(new Date().toISOString());
    }
    setIsRunning(true);

    if ('geolocation' in navigator) {
      setGpsStatus('Acquiring GPS...');
      watchIdRef.current = navigator.geolocation.watchPosition(
        (pos) => {
          setGpsStatus(`GPS active (±${Math.round(pos.coords.accuracy)}m)`);
          const prev = lastCoordRef.current;
          if (prev && pos.coords.accuracy <= 65) {
            const delta = haversineMeters(
              prev.lat,
              prev.lon,
              pos.coords.latitude,
              pos.coords.longitude,
            );
            if (delta >= 2 && delta <= 120) {
              setGpsDistanceMeters((d) => d + delta);
            }
          }
          lastCoordRef.current = {
            lat: pos.coords.latitude,
            lon: pos.coords.longitude,
          };
        },
        () => {
          setGpsStatus('GPS unavailable — timer only');
        },
        { enableHighAccuracy: true, maximumAge: 3000, timeout: 8000 },
      );
    } else {
      setGpsStatus('Browser Geolocation unsupported — timer only');
    }
  };

  const pauseLiveSession = () => {
    setIsRunning(false);
    if (watchIdRef.current !== null && 'geolocation' in navigator) {
      navigator.geolocation.clearWatch(watchIdRef.current);
      watchIdRef.current = null;
    }
  };

  const resetLiveSession = () => {
    pauseLiveSession();
    setElapsedSeconds(0);
    setGpsDistanceMeters(0);
    setStartedAtIso(null);
    lastCoordRef.current = null;
    setGpsStatus('Idle');
  };

  const syncLiveWorkout = async () => {
    const distanceKm = Number((gpsDistanceMeters / 1000).toFixed(2));
    if (elapsedSeconds < 30) {
      setSyncError('Session must be at least 30 seconds for backend validation.');
      return;
    }
    if (distanceKm <= 0) {
      setSyncError('No GPS distance recorded yet. Use the Manual Log form if testing indoors.');
      return;
    }

    await performSync({
      distanceKm,
      durationSeconds: elapsedSeconds,
      startedAt: startedAtIso ?? new Date(Date.now() - elapsedSeconds * 1000).toISOString(),
    });
  };

  const handleManualSubmit = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const dist = Number(manualDistanceKm);
    const mins = Number(manualMinutes);

    if (!Number.isFinite(dist) || dist <= 0) {
      setSyncError('Enter a valid positive distance in km.');
      return;
    }
    if (!Number.isFinite(mins) || mins < 1) {
      setSyncError('Duration must be at least 1 minute.');
      return;
    }

    const durationSeconds = Math.round(mins * 60);
    const startedAt = new Date(Date.now() - durationSeconds * 1000).toISOString();

    await performSync({
      distanceKm: dist,
      durationSeconds,
      startedAt,
    });
  };

  const performSync = async ({
    distanceKm,
    durationSeconds,
    startedAt,
  }: {
    distanceKm: number;
    durationSeconds: number;
    startedAt: string;
  }) => {
    setSyncError(null);
    setIsSyncing(true);
    try {
      const pace = computeAveragePace(distanceKm, durationSeconds);
      const speedKmh =
        durationSeconds > 0
          ? Number((distanceKm / (durationSeconds / 3600)).toFixed(2))
          : 0;
      const clientSessionId =
        typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
          ? `web-${crypto.randomUUID()}`
          : `web-${Date.now()}`;

      const res = await activityService.syncActivity({
        client_session_id: clientSessionId,
        activity_type: activityType,
        distance_km: Number(distanceKm.toFixed(2)),
        duration_seconds: durationSeconds,
        average_pace: `${pace} /km`,
        source: 'gps_estimate',
        started_at: startedAt,
        ended_at: new Date().toISOString(),
        device_provider: 'KINETRA Web',
        average_heart_rate: heartRate ? Number(heartRate) : null,
        calories_burned: calories ? Number(calories) : null,
        average_speed_kmh: speedKmh,
      });

      setSyncedActivityId(res.activity_id ?? null);
      setCompletedChallenges(res.completed_challenges ?? []);
      toast.success('Workout Synced', `Activity #${res.activity_id ?? ''} saved to database.`);
      resetLiveSession();
    } catch (err) {
      setSyncError(normalizeAxiosError(err).message);
    } finally {
      setIsSyncing(false);
    }
  };

  const gpsKm = gpsDistanceMeters / 1000;
  const livePace = computeAveragePace(gpsKm, elapsedSeconds);

  return (
    <div className="space-y-6">
      <SectionHeader
        eyebrow="activity_sync.php"
        title="Live Activity Tracker & Workout Logger"
        action={
          <Link to={ROUTE_PATHS.HISTORY}>
            <KinetraButton variant="outline" size="sm">
              View History
            </KinetraButton>
          </Link>
        }
      />

      {syncError ? (
        <KinetraBanner tone="error">{syncError}</KinetraBanner>
      ) : null}

      {syncedActivityId ? (
        <KinetraBanner
          tone="success"
          title={`Synced Activity #${syncedActivityId}`}
          action={
            <Link to={ROUTE_PATHS.HISTORY}>
              <KinetraButton size="sm" variant="outline">
                Open in History
              </KinetraButton>
            </Link>
          }
        >
          <span className="inline-flex items-center gap-1.5">
            <CheckCircle2 size={14} /> Saved cleanly in MySQL <code>activities</code>.
            {completedChallenges.length > 0
              ? ` Completed challenges: ${completedChallenges.join(', ')}.`
              : ''}
          </span>
        </KinetraBanner>
      ) : null}

      <div className="grid gap-6 lg:grid-cols-12">
        {/* Live Browser Stopwatch + GPS */}
        <KinetraCard className="lg:col-span-6 space-y-5" padding="lg">
          <div className="flex items-center justify-between gap-2">
            <div>
              <div className="k-eyebrow">Browser Telemetry</div>
              <h3 className="text-lg font-bold text-ink-primary">Live Session</h3>
            </div>
            <KinetraBadge tone={isRunning ? 'success' : 'neutral'}>
              {gpsStatus}
            </KinetraBadge>
          </div>

          <div className="grid grid-cols-3 gap-3">
            <MetricCard
              label="Elapsed"
              value={formatDurationSeconds(elapsedSeconds)}
              icon={<Timer size={15} />}
            />
            <MetricCard
              label="GPS Distance"
              value={formatDistanceKm(gpsKm)}
              unit="km"
              icon={<MapPin size={15} />}
            />
            <MetricCard
              label="Avg Pace"
              value={livePace}
              unit="/km"
              icon={<Activity size={15} />}
            />
          </div>

          <KinetraSelect
            label="Activity Type"
            value={activityType}
            onChange={(e) => setActivityType(e.target.value)}
            options={[
              { value: 'running', label: 'Running' },
              { value: 'walking', label: 'Walking' },
              { value: 'cycling', label: 'Cycling' },
              { value: 'swimming', label: 'Swimming' },
            ]}
          />

          <div className="flex flex-wrap gap-2.5">
            {!isRunning ? (
              <KinetraButton
                leftIcon={<Play size={15} />}
                onClick={startLiveSession}
              >
                {elapsedSeconds > 0 ? 'Resume' : 'Start Live GPS'}
              </KinetraButton>
            ) : (
              <KinetraButton
                variant="secondary"
                leftIcon={<Pause size={15} />}
                onClick={pauseLiveSession}
              >
                Pause
              </KinetraButton>
            )}

            <KinetraButton
              variant="outline"
              leftIcon={<RotateCcw size={15} />}
              onClick={resetLiveSession}
            >
              Reset
            </KinetraButton>

            <KinetraButton
              variant="primary"
              loading={isSyncing}
              disabled={elapsedSeconds < 30 || gpsDistanceMeters <= 0}
              leftIcon={<Save size={15} />}
              onClick={() => void syncLiveWorkout()}
            >
              Finish &amp; Sync
            </KinetraButton>
          </div>
        </KinetraCard>

        {/* Manual / Indoor Workout Sync */}
        <KinetraCard className="lg:col-span-6" padding="lg">
          <div className="k-eyebrow">Direct Sync</div>
          <h3 className="text-lg font-bold text-ink-primary mb-1">
            Log Completed Workout
          </h3>
          <p className="text-xs text-ink-gray mb-4">
            Submit completed session metrics directly to <code>activity_sync.php</code> (subject to server-side plausibility validation).
          </p>

          <form onSubmit={handleManualSubmit} noValidate className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <KinetraInput
                label="Distance (km)"
                type="number"
                step="0.01"
                min="0.1"
                value={manualDistanceKm}
                onChange={(e) => setManualDistanceKm(e.target.value)}
              />
              <KinetraInput
                label="Duration (minutes)"
                type="number"
                min="1"
                value={manualMinutes}
                onChange={(e) => setManualMinutes(e.target.value)}
              />
              <KinetraInput
                label="Avg Heart Rate (optional bpm)"
                type="number"
                min="40"
                max="240"
                placeholder="152"
                value={heartRate}
                onChange={(e) => setHeartRate(e.target.value)}
              />
              <KinetraInput
                label="Calories (optional kcal)"
                type="number"
                min="1"
                placeholder="340"
                value={calories}
                onChange={(e) => setCalories(e.target.value)}
              />
            </div>

            <KinetraButton
              type="submit"
              fullWidth
              loading={isSyncing}
              leftIcon={<Save size={15} />}
            >
              {isSyncing ? 'Syncing to backend...' : 'Sync Workout'}
            </KinetraButton>
          </form>
        </KinetraCard>
      </div>
    </div>
  );
}
