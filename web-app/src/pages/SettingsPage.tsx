import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Check, LogOut, Palette, RefreshCw, ShieldCheck, Watch } from 'lucide-react';
import { AccountSecurityCard } from '../components/auth/AccountSecurityCard';
import {
  ConfirmDialog,
  KinetraBadge,
  KinetraButton,
  KinetraCard,
  SectionHeader,
} from '../components/ui';
import { useAuth } from '../context/AuthContext';
import { useAppStore } from '../hooks/useAppStore';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { ROUTE_PATHS } from '../routes/routePaths';
import {
  ACCENT_PALETTES,
  THEME_MODES,
  VISUAL_STYLES,
} from '../theme/designTokens';
import { cn } from '../utils/cn';
import { envConfig } from '../utils/env';

export function SettingsPage() {
  useDocumentTitle(`Settings & Appearance — ${envConfig.appName}`);
  const { state, setThemeMode, setAccentColor, setVisualStyle } = useAppStore();
  const { user, tokenExpiresAt, revalidateSession, isRevalidating, signOut, isSigningOut } =
    useAuth();
  const toast = useToast();
  const [confirmSignOut, setConfirmSignOut] = useState(false);

  return (
    <div className="space-y-6">
      <SectionHeader
        eyebrow="appearance_get.php · appearance_update.php"
        title="Appearance & Cloud Theme"
        action={<KinetraBadge tone="success">Synced to MySQL</KinetraBadge>}
      />

      <div className="grid gap-6 lg:grid-cols-12">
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
                    onClick={() => {
                      setThemeMode(m.id);
                      toast.info('Theme updated', `${m.label} applied.`);
                    }}
                    className={cn(
                      'rounded-k-chip border p-2.5 text-left transition-colors',
                      active
                        ? 'border-brand-primary bg-brand-tint'
                        : 'border-surface-border bg-surface-base hover:border-brand-primary/40',
                    )}
                  >
                    <div className="text-xs font-bold text-ink-primary">{m.label}</div>
                    <div className="mt-0.5 text-[11px] text-ink-gray">{m.description}</div>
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
                    onClick={() => {
                      setVisualStyle(style.id);
                      toast.info('Visual style updated', style.label);
                    }}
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
                      {style.cardRadiusPx}px radius
                    </div>
                  </button>
                );
              })}
            </div>
          </div>
        </KinetraCard>

        <KinetraCard className="lg:col-span-7">
          <div className="flex items-center gap-2 mb-3">
            <Palette size={16} className="text-brand-primary" />
            <div className="k-eyebrow">Accent Palettes (9 Presets)</div>
          </div>
          <div className="grid gap-2.5 sm:grid-cols-3">
            {ACCENT_PALETTES.map((palette) => {
              const active = state.appearance.accentColor === palette.id;
              return (
                <button
                  key={palette.id}
                  type="button"
                  onClick={() => {
                    setAccentColor(palette.id);
                    toast.info('Accent updated', palette.displayName);
                  }}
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
                    {active ? <Check size={14} className="text-brand-primary" /> : null}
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

      <AccountSecurityCard />

      <KinetraCard padding="lg">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <div className="flex items-center gap-2">
              <ShieldCheck size={17} className="text-brand-primary" />
              <h3 className="text-base font-bold text-ink-primary">
                Session &amp; Device Controls
              </h3>
            </div>
            <p className="mt-1 text-xs text-ink-gray">
              Signed in as <strong>{user?.email}</strong> · API Base: <code>{envConfig.apiBaseUrl}</code>
              {tokenExpiresAt ? ` · Token expires ${tokenExpiresAt}` : ''}
            </p>
          </div>

          <div className="flex flex-wrap gap-2">
            <Link to={ROUTE_PATHS.CONNECTED_DEVICES}>
              <KinetraButton variant="outline" size="sm" leftIcon={<Watch size={14} />}>
                Devices
              </KinetraButton>
            </Link>
            <KinetraButton
              variant="outline"
              size="sm"
              loading={isRevalidating}
              leftIcon={<RefreshCw size={14} />}
              onClick={() =>
                void revalidateSession().then((ok) =>
                  ok
                    ? toast.success('Session valid', 'Active token verified.')
                    : toast.warning('Session check failed', 'Verify server connectivity.'),
                )
              }
            >
              Validate Token
            </KinetraButton>
            <KinetraButton
              variant="danger"
              size="sm"
              leftIcon={<LogOut size={14} />}
              onClick={() => setConfirmSignOut(true)}
            >
              Sign Out
            </KinetraButton>
          </div>
        </div>
      </KinetraCard>

      <ConfirmDialog
        open={confirmSignOut}
        onClose={() => setConfirmSignOut(false)}
        onConfirm={() => {
          setConfirmSignOut(false);
          void signOut();
        }}
        title="Sign out of KINETRA?"
        description="This revokes your active browser token via logout.php and returns to the welcome screen."
        confirmLabel="Sign Out"
        tone="danger"
        loading={isSigningOut}
      />
    </div>
  );
}
