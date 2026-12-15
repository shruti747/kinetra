import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Edit2,
  MapPin,
  Navigation,
  RefreshCw,
  Save,
  Search,
  Star,
  Trash2,
} from 'lucide-react';
import { RouteGeometryPreview } from '../components/RouteGeometryPreview';
import {
  ConfirmDialog,
  EmptyState,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraIconButton,
  KinetraInput,
  KinetraSelect,
  ModalDialog,
  SectionHeader,
  Skeleton,
} from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { normalizeAxiosError, routeService } from '../services';
import type {
  GeocodePlaceDto,
  RouteOptionDto,
  SavedRouteServerDto,
} from '../types/api';
import { envConfig } from '../utils/env';
import { formatDistanceKm, formatDurationSeconds } from '../utils/formatters';

export function RoutePlanningPage() {
  useDocumentTitle(`Route Planning — ${envConfig.appName}`);
  const toast = useToast();

  // Saved Routes
  const [savedRoutes, setSavedRoutes] = useState<SavedRouteServerDto[]>([]);
  const [isLoadingRoutes, setIsLoadingRoutes] = useState(true);
  const [routesError, setRoutesError] = useState<string | null>(null);
  const [routeFilter, setRouteFilter] = useState('');

  // Rename & Delete Modals
  const [renameTarget, setRenameTarget] = useState<SavedRouteServerDto | null>(null);
  const [renameValue, setRenameValue] = useState('');
  const [deleteTarget, setDeleteTarget] = useState<SavedRouteServerDto | null>(null);
  const [isMutating, setIsMutating] = useState(false);

  // Route Calculator
  const [activityType, setActivityType] = useState('RUNNING');
  const [mode, setMode] = useState<'point_to_point' | 'round_trip'>('point_to_point');
  const [targetKm, setTargetKm] = useState('5');
  const [startQuery, setStartQuery] = useState('');
  const [destQuery, setDestQuery] = useState('');
  const [startPlaces, setStartPlaces] = useState<GeocodePlaceDto[]>([]);
  const [destPlaces, setDestPlaces] = useState<GeocodePlaceDto[]>([]);
  const [selectedStart, setSelectedStart] = useState<GeocodePlaceDto | null>(null);
  const [selectedDest, setSelectedDest] = useState<GeocodePlaceDto | null>(null);
  const [isSearchingStart, setIsSearchingStart] = useState(false);
  const [isSearchingDest, setIsSearchingDest] = useState(false);

  const [plannedOptions, setPlannedOptions] = useState<RouteOptionDto[]>([]);
  const [plannerError, setPlannerError] = useState<string | null>(null);
  const [isPlanning, setIsPlanning] = useState(false);
  const [saveName, setSaveName] = useState('');

  const loadSavedRoutes = useCallback(async () => {
    setIsLoadingRoutes(true);
    setRoutesError(null);
    try {
      const res = await routeService.getSavedRoutes();
      setSavedRoutes(res.routes ?? []);
    } catch (err) {
      setRoutesError(normalizeAxiosError(err).message);
    } finally {
      setIsLoadingRoutes(false);
    }
  }, []);

  useEffect(() => {
    void loadSavedRoutes();
  }, [loadSavedRoutes]);

  const handleGeocode = async (which: 'start' | 'dest') => {
    const q = (which === 'start' ? startQuery : destQuery).trim();
    if (!q) return;
    setPlannerError(null);
    if (which === 'start') setIsSearchingStart(true);
    else setIsSearchingDest(true);

    try {
      const res = await routeService.searchPlaces({ q, limit: 5 });
      if (which === 'start') {
        setStartPlaces(res.places ?? []);
      } else {
        setDestPlaces(res.places ?? []);
      }
      if ((res.places ?? []).length === 0) {
        toast.info('No matches', `No places found for "${q}".`);
      }
    } catch (err) {
      setPlannerError(normalizeAxiosError(err).message);
    } finally {
      if (which === 'start') setIsSearchingStart(false);
      else setIsSearchingDest(false);
    }
  };

  const handleCalculateRoute = async () => {
    if (!selectedStart) {
      setPlannerError('Search and select a starting location first.');
      return;
    }
    if (mode === 'point_to_point' && !selectedDest) {
      setPlannerError('Search and select a destination for point-to-point routes.');
      return;
    }

    setPlannerError(null);
    setIsPlanning(true);
    try {
      const coords =
        mode === 'round_trip'
          ? [[selectedStart.longitude, selectedStart.latitude]]
          : [
              [selectedStart.longitude, selectedStart.latitude],
              [selectedDest!.longitude, selectedDest!.latitude],
            ];

      const res = await routeService.getDirections({
        activity_type: activityType,
        mode,
        coordinates: coords,
        target_distance_meters:
          mode === 'round_trip' ? Math.round(Number(targetKm || 5) * 1000) : undefined,
      });

      setPlannedOptions(res.routes ?? []);
      if ((res.routes ?? []).length > 0) {
        setSaveName(
          mode === 'round_trip'
            ? `${selectedStart.name} ${targetKm}km Loop`
            : `${selectedStart.name} to ${selectedDest?.name}`,
        );
      }
    } catch (err) {
      setPlannerError(normalizeAxiosError(err).message);
    } finally {
      setIsPlanning(false);
    }
  };

  const handleSaveOption = async (opt: RouteOptionDto) => {
    if (!selectedStart) return;
    const dest = mode === 'round_trip' ? selectedStart : selectedDest ?? selectedStart;
    const clientRouteId =
      typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
        ? crypto.randomUUID()
        : `route-${Date.now()}`;

    setIsMutating(true);
    try {
      await routeService.syncSavedRoute({
        action: 'save',
        client_route_id: clientRouteId,
        name: saveName.trim() || opt.option_label,
        activity_type: activityType,
        is_circular: mode === 'round_trip',
        start_name: selectedStart.name,
        start_lat: selectedStart.latitude,
        start_lon: selectedStart.longitude,
        destination_name: dest.name,
        destination_lat: dest.latitude,
        destination_lon: dest.longitude,
        geometry_json: JSON.stringify(opt.points),
        instructions_json: JSON.stringify(opt.instructions),
        distance_meters: opt.distance_meters,
        estimated_duration_seconds: opt.duration_seconds,
        elevation_gain_meters: opt.ascent_meters ?? null,
        elevation_loss_meters: opt.descent_meters ?? null,
        is_favourite: false,
      });
      toast.success('Route Saved', 'Added to your saved routes.');
      void loadSavedRoutes();
    } catch (err) {
      toast.error('Save Failed', normalizeAxiosError(err).message);
    } finally {
      setIsMutating(false);
    }
  };

  const handleToggleFavourite = async (route: SavedRouteServerDto) => {
    try {
      await routeService.syncSavedRoute({
        action: 'toggle_favourite',
        client_route_id: route.client_route_id,
        is_favourite: !route.is_favourite,
      });
      setSavedRoutes((prev) =>
        prev.map((r) =>
          r.client_route_id === route.client_route_id
            ? { ...r, is_favourite: !r.is_favourite }
            : r,
        ),
      );
    } catch (err) {
      toast.error('Update Failed', normalizeAxiosError(err).message);
    }
  };

  const handleConfirmRename = async () => {
    if (!renameTarget || !renameValue.trim()) return;
    setIsMutating(true);
    try {
      await routeService.syncSavedRoute({
        action: 'rename',
        client_route_id: renameTarget.client_route_id,
        name: renameValue.trim(),
      });
      toast.success('Route Renamed');
      setRenameTarget(null);
      void loadSavedRoutes();
    } catch (err) {
      toast.error('Rename Failed', normalizeAxiosError(err).message);
    } finally {
      setIsMutating(false);
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setIsMutating(true);
    try {
      await routeService.syncSavedRoute({
        action: 'delete',
        client_route_id: deleteTarget.client_route_id,
      });
      toast.success('Route Deleted');
      setDeleteTarget(null);
      void loadSavedRoutes();
    } catch (err) {
      toast.error('Delete Failed', normalizeAxiosError(err).message);
    } finally {
      setIsMutating(false);
    }
  };

  const filteredSaved = useMemo(() => {
    const q = routeFilter.trim().toLowerCase();
    if (!q) return savedRoutes;
    return savedRoutes.filter(
      (r) =>
        r.name.toLowerCase().includes(q) ||
        r.start_name.toLowerCase().includes(q) ||
        r.destination_name.toLowerCase().includes(q),
    );
  }, [routeFilter, savedRoutes]);

  return (
    <div className="space-y-6">
      <div className="grid gap-6 lg:grid-cols-12">
        {/* Route Planner */}
        <KinetraCard className="lg:col-span-6 space-y-4" padding="lg">
          <div>
            <div className="k-eyebrow">route_geocode.php · route_directions.php</div>
            <h2 className="text-lg font-bold text-ink-primary">Plan a Route</h2>
          </div>

          {plannerError ? (
            <KinetraBanner tone="warning">{plannerError}</KinetraBanner>
          ) : null}

          <div className="grid gap-3 sm:grid-cols-2">
            <KinetraSelect
              label="Activity Type"
              value={activityType}
              onChange={(e) => setActivityType(e.target.value)}
              options={[
                { value: 'RUNNING', label: 'Running' },
                { value: 'WALKING', label: 'Walking' },
                { value: 'CYCLING', label: 'Cycling' },
              ]}
            />
            <KinetraSelect
              label="Route Mode"
              value={mode}
              onChange={(e) =>
                setMode(e.target.value as 'point_to_point' | 'round_trip')
              }
              options={[
                { value: 'point_to_point', label: 'Point to Point' },
                { value: 'round_trip', label: 'Circular Loop' },
              ]}
            />
          </div>

          {/* Start Search */}
          <div className="space-y-2">
            <div className="flex items-end gap-2">
              <div className="flex-1">
                <KinetraInput
                  label="Start Location"
                  placeholder="e.g. Victoria Park, London"
                  value={startQuery}
                  onChange={(e) => setStartQuery(e.target.value)}
                  leadingIcon={<MapPin size={14} />}
                />
              </div>
              <KinetraButton
                size="md"
                variant="outline"
                loading={isSearchingStart}
                onClick={() => void handleGeocode('start')}
              >
                Search
              </KinetraButton>
            </div>
            {startPlaces.length > 0 ? (
              <div className="flex flex-wrap gap-1.5">
                {startPlaces.map((pl, idx) => (
                  <button
                    key={`${pl.name}-${idx}`}
                    type="button"
                    onClick={() => setSelectedStart(pl)}
                    className={`rounded-full border px-2.5 py-1 text-xs ${
                      selectedStart?.latitude === pl.latitude &&
                      selectedStart?.longitude === pl.longitude
                        ? 'border-brand-primary bg-brand-tint text-brand-primary font-bold'
                        : 'border-surface-border text-ink-gray'
                    }`}
                  >
                    {pl.name}
                  </button>
                ))}
              </div>
            ) : null}
          </div>

          {mode === 'point_to_point' ? (
            <div className="space-y-2">
              <div className="flex items-end gap-2">
                <div className="flex-1">
                  <KinetraInput
                    label="Destination"
                    placeholder="e.g. Greenwich Park"
                    value={destQuery}
                    onChange={(e) => setDestQuery(e.target.value)}
                    leadingIcon={<Navigation size={14} />}
                  />
                </div>
                <KinetraButton
                  size="md"
                  variant="outline"
                  loading={isSearchingDest}
                  onClick={() => void handleGeocode('dest')}
                >
                  Search
                </KinetraButton>
              </div>
              {destPlaces.length > 0 ? (
                <div className="flex flex-wrap gap-1.5">
                  {destPlaces.map((pl, idx) => (
                    <button
                      key={`${pl.name}-${idx}`}
                      type="button"
                      onClick={() => setSelectedDest(pl)}
                      className={`rounded-full border px-2.5 py-1 text-xs ${
                        selectedDest?.latitude === pl.latitude &&
                        selectedDest?.longitude === pl.longitude
                          ? 'border-brand-primary bg-brand-tint text-brand-primary font-bold'
                          : 'border-surface-border text-ink-gray'
                      }`}
                    >
                      {pl.name}
                    </button>
                  ))}
                </div>
              ) : null}
            </div>
          ) : (
            <KinetraInput
              label="Target Loop Distance (km)"
              type="number"
              min="1"
              max="150"
              value={targetKm}
              onChange={(e) => setTargetKm(e.target.value)}
            />
          )}

          <KinetraButton
            fullWidth
            loading={isPlanning}
            onClick={() => void handleCalculateRoute()}
          >
            {isPlanning ? 'Calculating...' : 'Calculate Route'}
          </KinetraButton>

          {plannedOptions.length > 0 ? (
            <div className="space-y-3 border-t border-surface-subtle pt-4">
              <KinetraInput
                label="Route Name to Save"
                value={saveName}
                onChange={(e) => setSaveName(e.target.value)}
              />
              {plannedOptions.map((opt, idx) => (
                <div
                  key={idx}
                  className="rounded-k-chip border border-surface-border bg-surface-base p-3.5 space-y-3"
                >
                  <div className="flex items-center justify-between gap-2">
                    <div>
                      <div className="text-sm font-bold text-ink-primary">
                        {opt.option_label}
                      </div>
                      <div className="text-xs text-ink-gray">
                        {formatDistanceKm(opt.distance_meters / 1000)} km ·{' '}
                        {formatDurationSeconds(opt.duration_seconds)}
                      </div>
                    </div>
                    <KinetraButton
                      size="sm"
                      loading={isMutating}
                      leftIcon={<Save size={14} />}
                      onClick={() => void handleSaveOption(opt)}
                    >
                      Save
                    </KinetraButton>
                  </div>
                  <RouteGeometryPreview points={opt.points} height={150} />
                </div>
              ))}
            </div>
          ) : null}
        </KinetraCard>

        {/* Saved Routes CRUD List */}
        <div className="lg:col-span-6 space-y-4">
          <SectionHeader
            eyebrow="routes_sync.php"
            title={`Saved Routes (${savedRoutes.length})`}
            action={
              <KinetraButton
                size="sm"
                variant="outline"
                leftIcon={<RefreshCw size={14} />}
                onClick={() => void loadSavedRoutes()}
              >
                Refresh
              </KinetraButton>
            }
          />

          <KinetraInput
            label="Filter Saved Routes"
            placeholder="Search route name or place..."
            value={routeFilter}
            onChange={(e) => setRouteFilter(e.target.value)}
            leadingIcon={<Search size={14} />}
          />

          {routesError ? (
            <KinetraBanner
              tone="error"
              action={
                <KinetraButton size="sm" variant="outline" onClick={() => void loadSavedRoutes()}>
                  Retry
                </KinetraButton>
              }
            >
              {routesError}
            </KinetraBanner>
          ) : null}

          {isLoadingRoutes ? (
            <div className="space-y-3">
              <Skeleton className="h-24 w-full" />
              <Skeleton className="h-24 w-full" />
            </div>
          ) : filteredSaved.length === 0 ? (
            <KinetraCard>
              <EmptyState
                title="No saved routes"
                description="Plan a route or save one from Android to manage it here."
                className="py-8"
              />
            </KinetraCard>
          ) : (
            <div className="space-y-3">
              {filteredSaved.map((route) => (
                <KinetraCard
                  key={route.client_route_id}
                  padding="md"
                  className="transition-colors duration-150 hover:border-brand-primary/40"
                >
                  <div className="flex items-start justify-between gap-3">
                    <Link
                      to={`/routes/${route.id}`}
                      className="min-w-0 flex-1 group"
                    >
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-bold text-sm text-ink-primary group-hover:text-brand-primary transition-colors">
                          {route.name}
                        </span>
                        <KinetraBadge size="sm" tone="brand">
                          {route.activity_type}
                        </KinetraBadge>
                      </div>
                      <div className="mt-1 text-xs text-ink-gray">
                        {route.start_name} → {route.destination_name}
                      </div>
                      <div className="k-tabular mt-1 text-xs font-semibold text-ink-secondary">
                        {formatDistanceKm(route.distance_meters / 1000)} km ·{' '}
                        {formatDurationSeconds(route.estimated_duration_seconds)}
                      </div>
                    </Link>

                    <div className="flex items-center gap-1.5 shrink-0">
                      <KinetraIconButton
                        icon={
                          <Star
                            size={15}
                            className={
                              route.is_favourite
                                ? 'fill-amber-400 text-amber-500'
                                : ''
                            }
                          />
                        }
                        label="Toggle favourite"
                        onClick={() => void handleToggleFavourite(route)}
                      />
                      <KinetraIconButton
                        icon={<Edit2 size={14} />}
                        label="Rename route"
                        onClick={() => {
                          setRenameTarget(route);
                          setRenameValue(route.name);
                        }}
                      />
                      <KinetraIconButton
                        icon={<Trash2 size={14} className="text-status-danger" />}
                        label="Delete route"
                        onClick={() => setDeleteTarget(route)}
                      />
                    </div>
                  </div>
                </KinetraCard>
              ))}
            </div>
          )}
        </div>
      </div>

      <ModalDialog
        open={Boolean(renameTarget)}
        onClose={() => setRenameTarget(null)}
        title="Rename Saved Route"
        footer={
          <>
            <KinetraButton variant="outline" onClick={() => setRenameTarget(null)}>
              Cancel
            </KinetraButton>
            <KinetraButton
              loading={isMutating}
              onClick={() => void handleConfirmRename()}
            >
              Save Name
            </KinetraButton>
          </>
        }
      >
        <KinetraInput
          label="Route Name"
          value={renameValue}
          onChange={(e) => setRenameValue(e.target.value)}
        />
      </ModalDialog>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={() => void handleConfirmDelete()}
        title="Delete saved route?"
        description={`Remove "${deleteTarget?.name ?? ''}" permanently from your saved routes?`}
        confirmLabel="Delete Route"
        tone="danger"
        loading={isMutating}
      />
    </div>
  );
}
