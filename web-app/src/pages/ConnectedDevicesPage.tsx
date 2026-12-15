import { useCallback, useEffect, useMemo, useState } from 'react';
import { RefreshCw, Watch } from 'lucide-react';
import {
  DataTable,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  type DataTableColumn,
} from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { activityService, normalizeAxiosError } from '../services';
import type { BackendActivityDto } from '../types/api';
import { envConfig } from '../utils/env';
import { formatDateShort, formatDistanceKm } from '../utils/formatters';

export function ConnectedDevicesPage() {
  useDocumentTitle(`Connected Devices — ${envConfig.appName}`);
  const [activities, setActivities] = useState<BackendActivityDto[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const load = useCallback(async () => {
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const res = await activityService.getMyActivities({ page: 1, limit: 50 });
      setActivities(res.activities ?? []);
    } catch (err) {
      setErrorMsg(normalizeAxiosError(err).message);
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const wearableSessions = useMemo(
    () =>
      activities.filter(
        (a) =>
          a.source === 'wearable_import' ||
          Boolean(a.device_provider && a.device_provider !== 'KINETRA Web'),
      ),
    [activities],
  );

  const columns: DataTableColumn<BackendActivityDto>[] = [
    {
      key: 'device_provider',
      header: 'Device / Provider',
      render: (r) => (
        <div className="flex items-center gap-2">
          <Watch size={15} className="text-brand-primary" />
          <span className="font-semibold text-ink-primary">
            {r.device_provider || 'Wearable Sensor'}
          </span>
        </div>
      ),
    },
    {
      key: 'activity_type',
      header: 'Sport',
      render: (r) => <span className="capitalize">{r.activity_type}</span>,
    },
    {
      key: 'distance_km',
      header: 'Distance',
      align: 'right',
      numeric: true,
      render: (r) => `${formatDistanceKm(Number(r.distance_km))} km`,
    },
    {
      key: 'average_heart_rate',
      header: 'Avg HR',
      align: 'right',
      numeric: true,
      render: (r) => (r.average_heart_rate ? `${r.average_heart_rate} bpm` : '—'),
    },
    {
      key: 'verified_steps',
      header: 'Steps',
      align: 'right',
      numeric: true,
      render: (r) => (r.verified_steps ? r.verified_steps.toLocaleString() : '—'),
    },
    {
      key: 'activity_date',
      header: 'Synced At',
      render: (r) => formatDateShort(r.activity_date),
    },
  ];

  return (
    <div className="space-y-6">
      <KinetraBanner
        tone="warning"
        title="Browser Hardware Limitation"
        action={
          <KinetraButton size="sm" variant="outline" leftIcon={<RefreshCw size={14} />} onClick={() => void load()}>
            Refresh
          </KinetraButton>
        }
      >
        Direct BLE heart-rate pairing, Android Health Connect, and Huawei Health SDK sync run natively on Android. All wearable-imported workouts synced from your mobile device appear below via <code>activities_get.php</code>.
      </KinetraBanner>

      {errorMsg ? <KinetraBanner tone="error">{errorMsg}</KinetraBanner> : null}

      <div className="flex items-center gap-2">
        <KinetraBadge tone="brand">
          {wearableSessions.length} Synced Device Records
        </KinetraBadge>
      </div>

      <DataTable
        columns={columns}
        data={wearableSessions}
        rowKey={(r) => r.id}
        isLoading={isLoading}
        emptyTitle="No wearable imports yet"
        emptyDescription="Pair a smartwatch or Health Connect on the KINETRA Android app to view synced device telemetry here."
      />
    </div>
  );
}
