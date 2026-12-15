import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { ChevronLeft, ChevronRight, LogOut, X } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useAppStore } from '../../hooks/useAppStore';
import { SIDEBAR_SECTIONS } from '../../routes/routeConfig';
import { ROUTE_PATHS } from '../../routes/routePaths';
import { cn } from '../../utils/cn';
import { resolveMediaUrl } from '../../utils/media';
import { BrandLogo } from '../BrandLogo';
import { OptimizedImage } from '../OptimizedImage';
import { ConfirmDialog, KinetraBadge, KinetraButton, KinetraIconButton } from '../ui';

function SidebarBody({
  collapsed,
  onNavigate,
  onRequestSignOut,
}: {
  collapsed: boolean;
  onNavigate?: () => void;
  onRequestSignOut: () => void;
}) {
  const { pathname } = useLocation();
  const { state } = useAppStore();
  const { user, isSigningOut } = useAuth();
  const role = state.workspaceRole;
  const avatarUrl = resolveMediaUrl(user?.profile_photo);
  const initials = (user?.name || 'AT').slice(0, 2).toUpperCase();

  return (
    <div className="flex h-full flex-col">
      <div className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
        {SIDEBAR_SECTIONS.map((section) => {
          const visibleItems = section.items.filter((item) =>
            item.roles.includes(role),
          );
          if (visibleItems.length === 0) return null;

          return (
            <div key={section.id}>
              {!collapsed ? (
                <div className="mb-1.5 px-3 text-[10px] font-bold uppercase tracking-[0.14em] text-ink-muted">
                  {section.heading}
                </div>
              ) : (
                <div className="mx-auto my-2 h-px w-6 bg-surface-subtle" />
              )}

              <ul className="space-y-1">
                {visibleItems.map((item) => {
                  const Icon = item.icon;
                  const isActive =
                    item.to === '/'
                      ? pathname === '/'
                      : pathname === item.to ||
                        pathname.startsWith(`${item.to}/`);

                  return (
                    <li key={item.to}>
                      <Link
                        to={item.to}
                        onClick={onNavigate}
                        title={collapsed ? item.label : undefined}
                        className={cn(
                          'k-focus-ring group flex items-center rounded-k-chip border px-3 py-2.5 text-[13px] transition-all duration-150',
                          collapsed ? 'justify-center px-2' : 'justify-between gap-2.5',
                          isActive
                            ? 'border-brand-primary/35 bg-brand-primary/15 text-ink-primary font-semibold'
                            : 'border-transparent text-ink-gray hover:bg-surface-elevated/70 hover:text-ink-primary font-medium',
                        )}
                      >
                        <span className="flex items-center gap-3 min-w-0">
                          <Icon
                            size={18}
                            className={cn(
                              'shrink-0 transition-colors',
                              isActive
                                ? 'text-brand-primary'
                                : 'text-ink-muted group-hover:text-ink-primary',
                            )}
                          />
                          {!collapsed ? (
                            <span className="truncate">{item.label}</span>
                          ) : null}
                        </span>

                        {!collapsed && item.badge ? (
                          <KinetraBadge
                            tone={isActive ? 'brand' : 'neutral'}
                            size="sm"
                          >
                            {item.badge}
                          </KinetraBadge>
                        ) : null}
                      </Link>
                    </li>
                  );
                })}
              </ul>
            </div>
          );
        })}
      </div>

      {/* Athlete / Role Identity Footer */}
      <div className="border-t border-surface-border p-3 space-y-2">
        <div
          className={cn(
            'flex items-center rounded-k-chip border border-surface-border bg-surface-base p-2.5',
            collapsed ? 'justify-center' : 'gap-3',
          )}
        >
          <OptimizedImage
            src={avatarUrl}
            alt={user?.name ?? 'Athlete'}
            className="h-8 w-8 shrink-0 rounded-full object-cover border border-surface-border"
            fallback={
              <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-brand-primary text-xs font-extrabold text-brand-onPrimary">
                {initials}
              </div>
            }
          />
          {!collapsed ? (
            <div className="min-w-0 flex-1">
              <div className="truncate text-xs font-bold text-ink-primary">
                {user?.name ?? 'Athlete'}
              </div>
              <div className="truncate text-[11px] text-ink-gray">
                {user?.email ?? ''}
              </div>
            </div>
          ) : null}
        </div>

        {!collapsed ? (
          <KinetraButton
            variant="outline"
            size="sm"
            fullWidth
            loading={isSigningOut}
            leftIcon={<LogOut size={14} />}
            onClick={onRequestSignOut}
          >
            {isSigningOut ? 'Signing out...' : 'Sign Out'}
          </KinetraButton>
        ) : (
          <div className="flex justify-center">
            <KinetraIconButton
              icon={<LogOut size={15} />}
              label="Sign Out"
              onClick={onRequestSignOut}
            />
          </div>
        )}
      </div>
    </div>
  );
}

export function Sidebar() {
  const { state, toggleSidebar, setMobileDrawerOpen } = useAppStore();
  const { signOut, isSigningOut } = useAuth();
  const [confirmSignOut, setConfirmSignOut] = useState(false);

  useEffect(() => {
    if (!state.mobileDrawerOpen) return;
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setMobileDrawerOpen(false);
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [state.mobileDrawerOpen, setMobileDrawerOpen]);

  return (
    <>
      {/* Desktop Persistent Sticky Collapsible Sidebar */}
      <aside
        aria-label="Primary Sidebar"
        className={cn(
          'relative z-10 hidden lg:sticky lg:top-0 lg:h-screen lg:flex lg:flex-col lg:shrink-0 border-r border-surface-border/75 bg-surface-nav/85 backdrop-blur-md transition-all duration-200',
          state.sidebarCollapsed ? 'lg:w-[76px]' : 'lg:w-[268px]',
        )}
      >
        <div
          className={cn(
            'flex h-16 items-center border-b border-surface-border px-3 shrink-0',
            state.sidebarCollapsed ? 'justify-center' : 'justify-between px-4',
          )}
        >
          <Link to={ROUTE_PATHS.HOME}>
            <BrandLogo
              compact={state.sidebarCollapsed}
              badgeStyle="matte"
              subtitle="Sports OS"
            />
          </Link>

          {!state.sidebarCollapsed ? (
            <KinetraIconButton
              icon={<ChevronLeft size={16} />}
              label="Collapse sidebar"
              variant="ghost"
              onClick={toggleSidebar}
            />
          ) : null}
        </div>

        {state.sidebarCollapsed ? (
          <div className="flex justify-center pt-3">
            <KinetraIconButton
              icon={<ChevronRight size={16} />}
              label="Expand sidebar"
              variant="outline"
              onClick={toggleSidebar}
            />
          </div>
        ) : null}

        <SidebarBody
          collapsed={state.sidebarCollapsed}
          onRequestSignOut={() => setConfirmSignOut(true)}
        />
      </aside>

      {/* Tablet & Mobile Slide-Over Drawer */}
      {state.mobileDrawerOpen ? (
        <div className="fixed inset-0 z-40 flex lg:hidden">
          <div
            className="fixed inset-0 bg-black/50 backdrop-blur-[2px]"
            onClick={() => setMobileDrawerOpen(false)}
            aria-hidden="true"
          />
          <aside
            aria-label="Mobile Navigation Drawer"
            className="relative z-10 flex w-[286px] max-w-[85vw] flex-col border-r border-surface-border bg-surface-card shadow-k-elevated animate-k-drawer-in"
          >
            <div className="flex h-16 items-center justify-between border-b border-surface-border px-4 shrink-0">
              <Link
                to={ROUTE_PATHS.HOME}
                onClick={() => setMobileDrawerOpen(false)}
              >
                <BrandLogo badgeStyle="matte" subtitle="Sports OS" />
              </Link>
              <KinetraIconButton
                icon={<X size={16} />}
                label="Close navigation menu"
                variant="ghost"
                onClick={() => setMobileDrawerOpen(false)}
              />
            </div>

            <SidebarBody
              collapsed={false}
              onNavigate={() => setMobileDrawerOpen(false)}
              onRequestSignOut={() => {
                setMobileDrawerOpen(false);
                setConfirmSignOut(true);
              }}
            />
          </aside>
        </div>
      ) : null}

      <ConfirmDialog
        open={confirmSignOut}
        onClose={() => setConfirmSignOut(false)}
        onConfirm={() => {
          setConfirmSignOut(false);
          void signOut();
        }}
        title="Sign out of KINETRA?"
        description="This revokes your active session token and returns you to the welcome screen."
        confirmLabel="Sign Out"
        tone="danger"
        loading={isSigningOut}
      />
    </>
  );
}
