import { useState } from 'react';
import {
  Activity,
  Bell,
  Check,
  Flame,
  Lock,
  Mail,
  MapPin,
  Plus,
  Search,
  Sparkles,
  Trash2,
} from 'lucide-react';
import {
  ConfirmDialog,
  DataTable,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraIconButton,
  KinetraInput,
  KinetraSelect,
  KinetraTextarea,
  MetricCard,
  MetricCardSkeleton,
  ModalDialog,
  ProgressTrack,
  SectionHeader,
  type DataTableColumn,
} from '../components/ui';
import { useAppStore } from '../hooks/useAppStore';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import {
  ACCENT_PALETTES,
  THEME_MODES,
  VISUAL_STYLES,
} from '../theme/designTokens';
import { cn } from '../utils/cn';

interface TelemetrySampleRow {
  id: number;
  session: string;
  sport: string;
  distanceKm: number;
  duration: string;
  source: 'Verified GPS' | 'Wearable Import' | 'Manual Entry';
}

const SAMPLE_TELEMETRY_ROWS: TelemetrySampleRow[] = [
  {
    id: 1,
    session: 'Thames Embankment Tempo',
    sport: 'Running',
    distanceKm: 10.4,
    duration: '47m 18s',
    source: 'Verified GPS',
  },
  {
    id: 2,
    session: 'Richmond Park Loop',
    sport: 'Cycling',
    distanceKm: 28.6,
    duration: '1h 04m',
    source: 'Wearable Import',
  },
  {
    id: 3,
    session: 'Regent Canal Recovery Walk',
    sport: 'Walking',
    distanceKm: 5.2,
    duration: '52m 10s',
    source: 'Manual Entry',
  },
];

export function DesignSystemPage() {
  useDocumentTitle('KINETRA — Design System & UI Workbench');

  const { state, setThemeMode, setAccentColor, setVisualStyle } = useAppStore();
  const toast = useToast();

  const [tableLoading, setTableLoading] = useState(false);
  const [tableEmpty, setTableEmpty] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [sampleEmail, setSampleEmail] = useState('alex.mercer@kinetra.app');
  const [samplePassword, setSamplePassword] = useState('telemetry2026');
  const [sampleSport, setSampleSport] = useState('running');

  const columns: DataTableColumn<TelemetrySampleRow>[] = [
    {
      key: 'session',
      header: 'Session',
      sortValue: (row) => row.session,
      render: (row) => (
        <div>
          <div className="font-semibold text-ink-primary">{row.session}</div>
          <div className="text-xs text-ink-muted">{row.sport}</div>
        </div>
      ),
    },
    {
      key: 'distanceKm',
      header: 'Distance',
      align: 'right',
      numeric: true,
      sortValue: (row) => row.distanceKm,
      render: (row) => `${row.distanceKm.toFixed(1)} km`,
    },
    {
      key: 'duration',
      header: 'Duration',
      align: 'right',
      numeric: true,
      render: (row) => row.duration,
    },
    {
      key: 'source',
      header: 'Source',
      render: (row) => (
        <KinetraBadge
          tone={
            row.source === 'Verified GPS'
              ? 'success'
              : row.source === 'Wearable Import'
                ? 'brand'
                : 'neutral'
          }
          size="sm"
        >
          {row.source}
        </KinetraBadge>
      ),
    },
  ];

  return (
    <div className="space-y-8">
      <KinetraBanner
        tone="info"
        title="KINETRA Web Design System Workbench"
        action={
          <KinetraButton
            size="sm"
            variant="outline"
            leftIcon={<Bell size={14} />}
            onClick={() =>
              toast.info(
                'Toast system active',
                'Queue supports success, warning, error, and info banners.',
              )
            }
          >
            Trigger Toast
          </KinetraButton>
        }
      >
        Adapted from Android <code>Color.kt</code>, <code>Theme.kt</code>, <code>AppearancePreferences.kt</code>, and <code>KinetraDesignSystem.kt</code> using crisp matte surfaces and responsive multi-column web layouts.
      </KinetraBanner>

      {/* 1. Theme, Visual Style & Accent Palettes */}
      <section className="space-y-4">
        <SectionHeader
          eyebrow="01 · Tokens & Appearance"
          title="Modes, Visual Styles & Accent Palettes"
        />

        <div className="grid gap-5 lg:grid-cols-12">
          <KinetraCard className="lg:col-span-5 space-y-5">
            <div>
              <div className="k-eyebrow mb-2.5">Theme Mode</div>
              <div className="grid grid-cols-3 gap-2">
                {THEME_MODES.map((m) => {
                  const active = state.appearance.themeMode === m.id;
                  return (
                    <button
                      key={m.id}
                      type="button"
                      onClick={() => setThemeMode(m.id)}
                      className={cn(
                        'rounded-k-chip border p-2.5 text-left transition-colors',
                        active
                          ? 'border-brand-primary bg-brand-tint'
                          : 'border-surface-border bg-surface-base hover:border-brand-primary/40',
                      )}
                    >
                      <div className="text-xs font-bold text-ink-primary">{m.label}</div>
                      <div className="mt-0.5 text-[11px] text-ink-gray">
                        {m.description}
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>

            <div>
              <div className="k-eyebrow mb-2.5">Visual Style</div>
              <div className="grid grid-cols-3 gap-2">
                {VISUAL_STYLES.map((style) => {
                  const active = state.appearance.visualStyle === style.id;
                  return (
                    <button
                      key={style.id}
                      type="button"
                      onClick={() => setVisualStyle(style.id)}
                      className={cn(
                        'rounded-k-chip border p-2.5 text-left transition-colors',
                        active
                          ? 'border-brand-primary bg-brand-tint'
                          : 'border-surface-border bg-surface-base hover:border-brand-primary/40',
                      )}
                    >
                      <div className="text-xs font-bold text-ink-primary truncate">
                        {style.label}
                      </div>
                      <div className="mt-0.5 text-[11px] text-ink-gray">
                        {style.cardRadiusPx}px card
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>
          </KinetraCard>

          <KinetraCard className="lg:col-span-7">
            <div className="k-eyebrow mb-3">Accent Palettes (9 Official Presets)</div>
            <div className="grid gap-2.5 sm:grid-cols-3">
              {ACCENT_PALETTES.map((palette) => {
                const active = state.appearance.accentColor === palette.id;
                return (
                  <button
                    key={palette.id}
                    type="button"
                    onClick={() => setAccentColor(palette.id)}
                    className={cn(
                      'rounded-k-chip border p-3 text-left transition-colors',
                      active
                        ? 'border-brand-primary bg-brand-tint'
                        : 'border-surface-border bg-surface-base hover:border-brand-primary/40',
                    )}
                  >
                    <div className="flex items-center justify-between gap-2 mb-2">
                      <div className="flex items-center gap-1.5">
                        {palette.swatches.map((hex, idx) => (
                          <span
                            key={`${palette.id}-${idx}`}
                            className="h-3.5 w-3.5 rounded-full border border-black/15"
                            style={{ backgroundColor: hex }}
                          />
                        ))}
                      </div>
                      {active ? (
                        <Check size={14} className="text-brand-primary" />
                      ) : null}
                    </div>
                    <div className="text-xs font-bold text-ink-primary">
                      {palette.displayName}
                    </div>
                    <div className="text-[11px] text-ink-gray truncate">
                      {palette.tagline}
                    </div>
                  </button>
                );
              })}
            </div>
          </KinetraCard>
        </div>
      </section>

      {/* 2. Typography & Metric Cards */}
      <section className="space-y-4">
        <SectionHeader
          eyebrow="02 · Typography & Telemetry"
          title="Athletic Scale & Metric Cards"
        />

        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCard
            label="Weekly Volume"
            value="44.2"
            unit="km"
            delta="+12%"
            deltaTone="positive"
            subtext="Sample design metric"
            icon={<Activity size={16} />}
          />
          <MetricCard
            label="Avg Pace"
            value="4:34"
            unit="/km"
            delta="-0:06"
            deltaTone="positive"
            subtext="Tabular-nums aligned"
            icon={<Flame size={16} />}
          />
          <MetricCard
            label="Route Count"
            value="14"
            unit="routes"
            subtext="Desktop 4-col grid"
            icon={<MapPin size={16} />}
          />
          <MetricCardSkeleton />
        </div>

        <KinetraCard>
          <div className="grid gap-6 md:grid-cols-2">
            <div className="space-y-2">
              <div className="k-eyebrow">Heading &amp; Eyebrow Hierarchy</div>
              <div className="text-3xl font-extrabold text-ink-primary">
                Display Title 30px
              </div>
              <div className="text-xl font-bold text-ink-primary">
                Section Heading 20px Bold
              </div>
              <p className="text-sm text-ink-gray leading-relaxed">
                Body typography balances contrast (#111111 light / #FFFFFF dark) with comfortable multi-column measure for desktop reading.
              </p>
            </div>
            <div className="space-y-3">
              <div className="k-eyebrow">Badges &amp; Progress Track</div>
              <div className="flex flex-wrap gap-2">
                <KinetraBadge tone="brand">Brand Primary</KinetraBadge>
                <KinetraBadge tone="dark">Matte Black</KinetraBadge>
                <KinetraBadge tone="success">PHP Verified</KinetraBadge>
                <KinetraBadge tone="warning">Simulated UI</KinetraBadge>
                <KinetraBadge tone="danger">Alert State</KinetraBadge>
              </div>
              <div className="pt-2 space-y-1.5">
                <div className="flex justify-between text-xs font-semibold">
                  <span className="text-ink-gray">Weekly Target Progress</span>
                  <span className="k-tabular text-brand-primary">69%</span>
                </div>
                <ProgressTrack value={69} />
              </div>
            </div>
          </div>
        </KinetraCard>
      </section>

      {/* 3. Buttons & Inputs */}
      <section className="space-y-4">
        <SectionHeader
          eyebrow="03 · Controls & Forms"
          title="Buttons, Icon Actions & Inputs"
        />

        <div className="grid gap-5 lg:grid-cols-12">
          <KinetraCard className="lg:col-span-6 space-y-4">
            <div className="k-eyebrow">Button Variants &amp; Dialog Triggers</div>
            <div className="flex flex-wrap gap-2.5">
              <KinetraButton leftIcon={<Plus size={15} />}>
                Primary Action
              </KinetraButton>
              <KinetraButton variant="secondary">Secondary</KinetraButton>
              <KinetraButton variant="outline">Outline</KinetraButton>
              <KinetraButton variant="ghost">Ghost</KinetraButton>
              <KinetraButton variant="danger" leftIcon={<Trash2 size={14} />}>
                Danger
              </KinetraButton>
              <KinetraButton loading>Loading</KinetraButton>
              <KinetraIconButton icon={<Search size={16} />} label="Search" />
            </div>

            <div className="border-t border-surface-subtle pt-4">
              <div className="k-eyebrow mb-2.5">Interactive Overlays &amp; Notifications</div>
              <div className="flex flex-wrap gap-2">
                <KinetraButton
                  size="sm"
                  variant="outline"
                  leftIcon={<Sparkles size={14} />}
                  onClick={() => setModalOpen(true)}
                >
                  Open Modal Dialog
                </KinetraButton>
                <KinetraButton
                  size="sm"
                  variant="outline"
                  onClick={() => setConfirmOpen(true)}
                >
                  Open Confirm Dialog
                </KinetraButton>
                <KinetraButton
                  size="sm"
                  variant="secondary"
                  onClick={() =>
                    toast.success('Workout Synced', 'Activity uploaded cleanly.')
                  }
                >
                  Success Toast
                </KinetraButton>
                <KinetraButton
                  size="sm"
                  variant="secondary"
                  onClick={() =>
                    toast.warning('Simulated Preview', 'No backend write executed.')
                  }
                >
                  Warning Toast
                </KinetraButton>
              </div>
            </div>
          </KinetraCard>

          <KinetraCard className="lg:col-span-6 space-y-4">
            <div className="k-eyebrow">Form Controls</div>
            <div className="grid gap-3.5 sm:grid-cols-2">
              <KinetraInput
                label="Email Input"
                leadingIcon={<Mail size={15} />}
                value={sampleEmail}
                onChange={(e) => setSampleEmail(e.target.value)}
              />
              <KinetraInput
                label="Password Toggle"
                isPassword
                leadingIcon={<Lock size={15} />}
                value={samplePassword}
                onChange={(e) => setSamplePassword(e.target.value)}
              />
            </div>

            <div className="grid gap-3.5 sm:grid-cols-2">
              <KinetraSelect
                label="Sport Category"
                value={sampleSport}
                onChange={(e) => setSampleSport(e.target.value)}
                options={[
                  { value: 'running', label: 'Running' },
                  { value: 'cycling', label: 'Cycling' },
                  { value: 'walking', label: 'Walking' },
                ]}
              />
              <KinetraInput
                label="Validation Error State"
                defaultValue="invalid-input"
                error="Pace must follow mm:ss format."
              />
            </div>

            <KinetraTextarea
              label="Notes Field"
              rows={2}
              placeholder="Optional workout reflection or club note..."
            />
          </KinetraCard>
        </div>
      </section>

      {/* 4. Data Table, Loading & Empty States */}
      <section className="space-y-4">
        <SectionHeader
          eyebrow="04 · Data Presentation"
          title="Sortable Table, Loading Skeleton & Empty State"
          action={
            <div className="flex flex-wrap gap-2">
              <KinetraButton
                size="sm"
                variant={tableLoading ? 'primary' : 'outline'}
                onClick={() => {
                  setTableLoading((prev) => !prev);
                  setTableEmpty(false);
                }}
              >
                {tableLoading ? 'Showing Skeleton' : 'Toggle Skeleton'}
              </KinetraButton>
              <KinetraButton
                size="sm"
                variant={tableEmpty ? 'primary' : 'outline'}
                onClick={() => {
                  setTableEmpty((prev) => !prev);
                  setTableLoading(false);
                }}
              >
                {tableEmpty ? 'Showing Empty State' : 'Toggle Empty State'}
              </KinetraButton>
            </div>
          }
        />

        <DataTable
          columns={columns}
          data={tableEmpty ? [] : SAMPLE_TELEMETRY_ROWS}
          rowKey={(row) => row.id}
          isLoading={tableLoading}
          emptyTitle="No recorded sessions yet"
          emptyDescription="Completed workouts from browser telemetry or wearable sync will appear in this table."
          emptyAction={
            <KinetraButton size="sm" onClick={() => setTableEmpty(false)}>
              Restore Sample Rows
            </KinetraButton>
          }
          onRowClick={(row) =>
            toast.info(row.session, `${row.distanceKm} km · ${row.duration}`)
          }
        />
      </section>

      {/* Modals */}
      <ModalDialog
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        eyebrow="Dialog Primitive"
        title="Reusable KINETRA Modal"
        description="Accessible keyboard-dismissible dialog container for route saving, club creation, and workout logging."
        footer={
          <>
            <KinetraButton variant="outline" onClick={() => setModalOpen(false)}>
              Cancel
            </KinetraButton>
            <KinetraButton
              onClick={() => {
                setModalOpen(false);
                toast.success('Action Confirmed', 'Modal callback triggered cleanly.');
              }}
            >
              Confirm
            </KinetraButton>
          </>
        }
      >
        <p className="text-sm text-ink-gray leading-relaxed">
          Backdrop blur, focus ring styling, Escape key dismissal, and body scroll lock work automatically across desktop and mobile viewports.
        </p>
      </ModalDialog>

      <ConfirmDialog
        open={confirmOpen}
        onClose={() => setConfirmOpen(false)}
        onConfirm={() => {
          setConfirmOpen(false);
          toast.error('Confirm Action Triggered', 'Destructive confirmation verified.');
        }}
        title="Cancel registration preview?"
        description="ConfirmDialog provides consistent warning/destructive confirmation flows across web screens."
        confirmLabel="Confirm Action"
        tone="danger"
      />
    </div>
  );
}
