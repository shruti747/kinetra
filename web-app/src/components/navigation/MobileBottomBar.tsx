import { Link, useLocation } from 'react-router-dom';
import { MOBILE_BOTTOM_TABS } from '../../routes/routeConfig';
import { cn } from '../../utils/cn';

export function MobileBottomBar() {
  const { pathname } = useLocation();

  return (
    <nav
      aria-label="Mobile bottom navigation"
      className="fixed inset-x-3 bottom-3 z-30 md:hidden"
    >
      <div className="mx-auto flex h-16 max-w-md items-center justify-around rounded-[26px] border border-surface-border bg-surface-nav/95 px-2 shadow-k-elevated backdrop-blur-md">
        {MOBILE_BOTTOM_TABS.map((tab) => {
          const Icon = tab.icon;
          const active =
            tab.to === '/'
              ? pathname === '/'
              : pathname === tab.to || pathname.startsWith(`${tab.to}/`);

          return (
            <Link
              key={tab.to}
              to={tab.to}
              className={cn(
                'flex flex-1 flex-col items-center justify-center gap-0.5 py-1 transition-colors',
                active ? 'text-brand-primary' : 'text-ink-muted',
              )}
            >
              <span
                className={cn(
                  'flex h-7 w-10 items-center justify-center rounded-full transition-colors',
                  active ? 'bg-brand-tint' : 'bg-transparent',
                )}
              >
                <Icon size={18} />
              </span>
              <span
                className={cn(
                  'text-[10px] leading-none',
                  active ? 'font-bold' : 'font-medium',
                )}
              >
                {tab.label}
              </span>
            </Link>
          );
        })}
      </div>
    </nav>
  );
}
