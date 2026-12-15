import { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  Bell,
  Check,
  LogOut,
  Menu,
  Moon,
  Palette,
  Sun,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useAppStore } from '../../hooks/useAppStore';
import { resolveRouteMeta } from '../../routes/routeConfig';
import { ROUTE_PATHS } from '../../routes/routePaths';
import { profileService } from '../../services';
import {
  ACCENT_PALETTES,
  THEME_MODES,
  VISUAL_STYLES,
} from '../../theme/designTokens';
import { cn } from '../../utils/cn';
import { KinetraBadge, KinetraIconButton } from '../ui';

export function Navbar() {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const {
    state,
    isDark,
    toggleLightDark,
    setThemeMode,
    setAccentColor,
    setVisualStyle,
    setMobileDrawerOpen,
    setWorkspaceRole,
  } = useAppStore();

  const { user, signOut, isSigningOut } = useAuth();
  const [paletteOpen, setPaletteOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const popoverRef = useRef<HTMLDivElement>(null);

  const meta = resolveRouteMeta(pathname);

  useEffect(() => {
    if (!user?.id) {
      setUnreadCount(0);
      return;
    }
    let active = true;
    void profileService
      .getNotifications(user.id)
      .then((res) => {
        if (active && res.success) {
          setUnreadCount(res.unread_count ?? 0);
        }
      })
      .catch(() => undefined);
    return () => {
      active = false;
    };
  }, [user?.id]);

  useEffect(() => {
    if (!paletteOpen) return;
    const onPointerDown = (event: MouseEvent) => {
      if (
        popoverRef.current &&
        !popoverRef.current.contains(event.target as Node)
      ) {
        setPaletteOpen(false);
      }
    };
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setPaletteOpen(false);
    };
    window.addEventListener('mousedown', onPointerDown);
    window.addEventListener('keydown', onKeyDown);
    return () => {
      window.removeEventListener('mousedown', onPointerDown);
      window.removeEventListener('keydown', onKeyDown);
    };
  }, [paletteOpen]);

  return (
    <header className="sticky top-0 z-20 flex h-16 items-center justify-between gap-4 border-b border-surface-border/75 bg-surface-nav/80 px-4 backdrop-blur-md sm:px-6">
      <div className="flex items-center gap-3 min-w-0">
        <KinetraIconButton
          icon={<Menu size={18} />}
          label="Open navigation menu"
          variant="outline"
          className="lg:hidden"
          onClick={() => setMobileDrawerOpen(true)}
        />

        <div className="min-w-0">
          <div className="flex items-center gap-2 min-w-0">
            <span className="k-eyebrow truncate">{meta.eyebrow}</span>
            <KinetraBadge
              size="sm"
              className="hidden sm:inline-flex"
              tone={
                meta.backendStatus === 'verified'
                  ? 'success'
                  : meta.backendStatus === 'simulated'
                    ? 'warning'
                    : 'brand'
              }
            >
              {meta.backendStatus === 'verified'
                ? 'PHP API Mapped'
                : meta.backendStatus === 'simulated'
                  ? 'Simulated UI'
                  : 'Design System'}
            </KinetraBadge>
          </div>
          <h1 className="truncate text-base sm:text-lg font-bold text-ink-primary">
            {meta.title}
          </h1>
        </div>
      </div>

      <div className="flex items-center gap-2 sm:gap-2.5 shrink-0">
        {/* Desktop Role Preview Toggle */}
        <div
          role="group"
          aria-label="Workspace role switcher"
          className="hidden md:inline-flex items-center rounded-full border border-surface-border bg-surface-base p-0.5 text-xs"
        >
          <button
            type="button"
            onClick={() => {
              setWorkspaceRole('athlete');
              if (pathname === ROUTE_PATHS.ORGANIZER) {
                navigate(ROUTE_PATHS.HOME);
              }
            }}
            className={cn(
              'rounded-full px-3 py-1 font-semibold transition-colors',
              state.workspaceRole === 'athlete'
                ? 'bg-brand-primary text-brand-onPrimary'
                : 'text-ink-gray hover:text-ink-primary',
            )}
          >
            Athlete
          </button>
          <button
            type="button"
            onClick={() => {
              setWorkspaceRole('organizer');
              if (pathname === ROUTE_PATHS.HOME) {
                navigate(ROUTE_PATHS.ORGANIZER);
              }
            }}
            className={cn(
              'rounded-full px-3 py-1 font-semibold transition-colors',
              state.workspaceRole === 'organizer'
                ? 'bg-brand-primary text-brand-onPrimary'
                : 'text-ink-gray hover:text-ink-primary',
            )}
          >
            Organizer
          </button>
        </div>

        {/* Quick Sign Out */}
        <KinetraIconButton
          icon={<LogOut size={16} />}
          label={isSigningOut ? 'Signing out...' : 'Sign Out'}
          disabled={isSigningOut}
          onClick={() => void signOut()}
        />

        {/* Appearance Popover */}
        <div className="relative" ref={popoverRef}>
          <KinetraIconButton
            icon={<Palette size={17} />}
            label="Appearance & theme presets"
            onClick={() => setPaletteOpen((prev) => !prev)}
          />

          {paletteOpen ? (
            <div className="absolute right-0 mt-2 w-72 rounded-k-card border border-surface-border bg-surface-card p-4 shadow-k-elevated animate-k-dialog-in">
              <div className="k-eyebrow mb-2">Theme Mode</div>
              <div className="grid grid-cols-3 gap-1.5 mb-3.5">
                {THEME_MODES.map((m) => {
                  const active = state.appearance.themeMode === m.id;
                  return (
                    <button
                      key={m.id}
                      type="button"
                      onClick={() => setThemeMode(m.id)}
                      className={cn(
                        'rounded-lg border px-2 py-1.5 text-[11px] font-semibold transition-colors',
                        active
                          ? 'border-brand-primary bg-brand-tint text-brand-primary'
                          : 'border-surface-border text-ink-gray hover:text-ink-primary',
                      )}
                    >
                      {m.id === 'SYSTEM'
                        ? 'Auto'
                        : m.id === 'DARK'
                          ? 'Dark'
                          : 'Light'}
                    </button>
                  );
                })}
              </div>

              <div className="k-eyebrow mb-2">Visual Style</div>
              <div className="grid grid-cols-3 gap-1.5 mb-3.5">
                {VISUAL_STYLES.map((style) => {
                  const active = state.appearance.visualStyle === style.id;
                  return (
                    <button
                      key={style.id}
                      type="button"
                      onClick={() => setVisualStyle(style.id)}
                      className={cn(
                        'rounded-lg border px-2 py-1.5 text-[11px] font-semibold transition-colors truncate',
                        active
                          ? 'border-brand-primary bg-brand-tint text-brand-primary'
                          : 'border-surface-border text-ink-gray hover:text-ink-primary',
                      )}
                    >
                      {style.id === 'CLEAN_MINIMAL'
                        ? 'Minimal'
                        : style.id === 'ROUNDED_SOFT'
                          ? 'Soft'
                          : 'Sporty'}
                    </button>
                  );
                })}
              </div>

              <div className="k-eyebrow mb-2">Accent Palette (9)</div>
              <div className="grid grid-cols-3 gap-1.5">
                {ACCENT_PALETTES.map((palette) => {
                  const active = state.appearance.accentColor === palette.id;
                  return (
                    <button
                      key={palette.id}
                      type="button"
                      onClick={() => setAccentColor(palette.id)}
                      className={cn(
                        'flex items-center justify-between rounded-lg border p-2 text-left transition-colors',
                        active
                          ? 'border-brand-primary bg-brand-tint'
                          : 'border-surface-border hover:border-brand-primary/40',
                      )}
                      title={palette.displayName}
                    >
                      <span
                        className="h-3.5 w-3.5 rounded-full border border-black/15"
                        style={{ backgroundColor: palette.primaryLight }}
                      />
                      {active ? (
                        <Check size={12} className="text-brand-primary" />
                      ) : null}
                    </button>
                  );
                })}
              </div>
            </div>
          ) : null}
        </div>

        <KinetraIconButton
          icon={isDark ? <Sun size={17} /> : <Moon size={17} />}
          label={isDark ? 'Switch to Light mode' : 'Switch to Dark mode'}
          onClick={toggleLightDark}
        />

        <Link
          to={ROUTE_PATHS.NOTIFICATIONS}
          aria-label="Open notifications"
          className="relative inline-flex h-9 w-9 items-center justify-center rounded-k-chip border border-surface-border bg-surface-card text-ink-secondary hover:border-brand-primary hover:text-brand-primary transition-colors"
        >
          <Bell size={17} />
          {unreadCount > 0 ? (
            <span className="absolute -right-1 -top-1 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-brand-primary px-1 text-[9px] font-bold text-brand-onPrimary">
              {unreadCount > 99 ? '99+' : unreadCount}
            </span>
          ) : null}
        </Link>
      </div>
    </header>
  );
}
