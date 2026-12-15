import { Map } from 'lucide-react';
import { EmptyState } from './ui/EmptyState';

export interface GeoPoint {
  lat: number;
  lon: number;
}

export function RouteGeometryPreview({
  points,
  height = 200,
}: {
  points: GeoPoint[];
  height?: number;
}) {
  if (points.length < 2) {
    return (
      <EmptyState
        icon={<Map size={20} />}
        title="No route geometry"
        description="Calculate or select a route with coordinates to preview its path."
        className="py-8"
      />
    );
  }

  const lons = points.map((p) => p.lon);
  const lats = points.map((p) => p.lat);
  const minLon = Math.min(...lons);
  const maxLon = Math.max(...lons);
  const minLat = Math.min(...lats);
  const maxLat = Math.max(...lats);

  const width = 420;
  const pad = 22;
  const lonSpan = Math.max(maxLon - minLon, 0.0005);
  const latSpan = Math.max(maxLat - minLat, 0.0005);

  const projected = points.map((p) => {
    const x = pad + ((p.lon - minLon) / lonSpan) * (width - pad * 2);
    const y = height - pad - ((p.lat - minLat) / latSpan) * (height - pad * 2);
    return { x, y };
  });

  const polylinePoints = projected
    .map((pt) => `${pt.x.toFixed(1)},${pt.y.toFixed(1)}`)
    .join(' ');
  const start = projected[0];
  const end = projected[projected.length - 1];

  return (
    <div className="overflow-hidden rounded-k-chip border border-surface-border bg-surface-base">
      <svg
        viewBox={`0 0 ${width} ${height}`}
        className="w-full h-auto block"
        role="img"
        aria-label="Route path preview"
      >
        <polyline
          fill="none"
          stroke="rgb(var(--k-primary-rgb))"
          strokeWidth="4"
          strokeLinecap="round"
          strokeLinejoin="round"
          points={polylinePoints}
        />
        <circle
          cx={start.x}
          cy={start.y}
          r="6"
          fill="rgb(var(--k-green-rgb))"
          stroke="#FFFFFF"
          strokeWidth="2"
        />
        <circle
          cx={end.x}
          cy={end.y}
          r="6"
          fill="rgb(var(--k-primary-rgb))"
          stroke="#FFFFFF"
          strokeWidth="2"
        />
      </svg>
    </div>
  );
}
