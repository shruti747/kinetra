import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Play, Star } from 'lucide-react';
import {
  RouteGeometryPreview,
  type GeoPoint,
} from '../components/RouteGeometryPreview';
import {
  EmptyState,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  MetricCard,
  Skeleton,
} from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { ROUTE_PATHS } from '../routes/routePaths';
import { normalizeAxiosError, routeService } from '../services';
import type {
  RouteInstructionDto,
  SavedRouteServerDto,
} from '../types/api';
import { envConfig } from '../utils/env';
import { formatDistanceKm, formatDurationSeconds } from '../utils/formatters';

export function RouteDetailsPage() {
  const { routeId } = useParams<{ routeId: string }>();
  const navigate = useNavigate();
  const toast = useToast();

  const [route, setRoute] = useState<SavedRouteServerDto | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useDocumentTitle(`${route?.name ?? 'Route Details'} — ${envConfig.appName}`);

  const loadRoute = useCallback(async () => {
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await routeService.getSavedRoutes();
      const found =
        (res.routes ?? []).find(
          (r) => String(r.id) === routeId || r.client_route_id === routeId,
        ) ?? null;
      setRoute(found);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, [routeId]);

  useEffect(() => {
    void loadRoute();
  }, [loadRoute]);

  const points = useMemo<GeoPoint[]>(() => {
    if (!route?.geometry_json) return [];
    try {
      const parsed = JSON.parse(route.geometry_json) as GeoPoint[];
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  }, [route?.geometry_json]);

  const instructions = useMemo<RouteInstructionDto[]>(() => {
    if (!route?.instructions_json) return [];
    try {
      const parsed = JSON.parse(route.instructions_json) as RouteInstructionDto[];
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  }, [route?.instructions_json]);

  const handleMarkUsedAndTrack = async () => {
    if (!route) return;
    await routeService
      .syncSavedRoute({
        action: 'mark_used',
        client_route_id: route.client_route_id,
      })
      .catch(() => undefined);
    toast.info('Route Selected', `Ready to track ${route.name}.`);
    navigate(ROUTE_PATHS.LIVE_TRACKING);
  };

  if (isLoading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-32 w-full" />
        <Skeleton className="h-52 w-full" />
      </div>
    );
  }

  if (errorMsg) {
    return <KinetraBanner tone="error">{errorMsg}</KinetraBanner>;
  }

  if (!route) {
    return (
      <KinetraCard>
        <EmptyState
          title="Route not found"
          description="This saved route may have been deleted."
          action={
            <Link to={ROUTE_PATHS.ROUTES}>
              <KinetraButton size="sm">Back to Routes</KinetraButton>
            </Link>
          }
        />
      </KinetraCard>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <Link to={ROUTE_PATHS.ROUTES}>
          <KinetraButton variant="ghost" size="sm" leftIcon={<ArrowLeft size={14} />}>
            All Routes
          </KinetraButton>
        </Link>
        <KinetraButton
          size="sm"
          leftIcon={<Play size={14} />}
          onClick={() => void handleMarkUsedAndTrack()}
        >
          Start Workout on Route
        </KinetraButton>
      </div>

      <KinetraCard padding="lg" className="space-y-4">
        <div className="flex flex-wrap items-center gap-2">
          <KinetraBadge tone="brand">{route.activity_type}</KinetraBadge>
          {route.is_favourite ? (
            <KinetraBadge tone="warning" icon={<Star size={11} />}>
              Favourite
            </KinetraBadge>
          ) : null}
        </div>
        <h2 className="text-2xl font-extrabold text-ink-primary">{route.name}</h2>
        <p className="text-xs text-ink-gray">
          {route.start_name} → {route.destination_name}
        </p>

        <div className="grid gap-3 sm:grid-cols-3">
          <MetricCard
            label="Distance"
            value={formatDistanceKm(route.distance_meters / 1000)}
            unit="km"
          />
          <MetricCard
            label="Est. Duration"
            value={formatDurationSeconds(route.estimated_duration_seconds)}
          />
          <MetricCard
            label="Elevation Gain"
            value={
              route.elevation_gain_meters !== null &&
              route.elevation_gain_meters !== undefined
                ? `${Math.round(route.elevation_gain_meters)} m`
                : '—'
            }
          />
        </div>

        <RouteGeometryPreview points={points} height={240} />
      </KinetraCard>

      <KinetraCard padding="lg">
        <h3 className="text-base font-bold text-ink-primary mb-3">
          Turn-by-Turn Instructions ({instructions.length})
        </h3>
        {instructions.length === 0 ? (
          <p className="text-xs text-ink-gray">
            No turn-by-turn steps stored for this route.
          </p>
        ) : (
          <ol className="space-y-2 text-xs">
            {instructions.map((step, idx) => (
              <li
                key={idx}
                className="flex items-center justify-between gap-3 rounded-k-chip border border-surface-border bg-surface-base px-3.5 py-2.5"
              >
                <span className="font-medium text-ink-primary">
                  {idx + 1}. {step.instruction}
                </span>
                <span className="k-tabular text-ink-muted shrink-0">
                  {Math.round(step.distance_meters)} m
                </span>
              </li>
            ))}
          </ol>
        )}
      </KinetraCard>
    </div>
  );
}
