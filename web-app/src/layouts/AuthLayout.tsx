import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Moon, ShieldCheck, Sun } from 'lucide-react';
import { BrandLogo } from '../components/BrandLogo';
import { KinetraAtmosphereBackground } from '../components/KinetraAtmosphereBackground';
import { KinetraIconButton, ToastViewport } from '../components/ui';
import { useAppStore } from '../hooks/useAppStore';
import { ROUTE_PATHS } from '../routes/routePaths';

export function AuthLayout({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle: string;
  children: ReactNode;
}) {
  const { isDark, toggleLightDark } = useAppStore();

  return (
    <div className="relative min-h-screen bg-surface-canvas text-ink-primary flex flex-col">
      <KinetraAtmosphereBackground />
      <div className="relative z-10 mx-auto flex w-full max-w-6xl items-center justify-between px-4 py-4 sm:px-6">
        <Link to={ROUTE_PATHS.WELCOME}>
          <BrandLogo badgeStyle="matte" subtitle="Motion Telemetry" />
        </Link>

        <div className="flex items-center gap-2.5">
          <KinetraIconButton
            icon={isDark ? <Sun size={16} /> : <Moon size={16} />}
            label="Toggle light or dark theme"
            onClick={toggleLightDark}
          />
        </div>
      </div>

      <main className="mx-auto grid w-full max-w-6xl flex-1 items-center gap-8 px-4 py-8 sm:px-6 lg:grid-cols-12 lg:gap-12">
        {/* Desktop Left Editorial Column */}
        <section className="hidden lg:col-span-6 lg:block">
          <div className="rounded-k-card border border-surface-border bg-surface-card p-8 shadow-k-card">
            <div className="k-eyebrow text-brand-primary">
              Precision Sports Platform
            </div>
            <h1 className="mt-3 text-3xl font-extrabold tracking-tight text-ink-primary leading-tight">
              Designed for clarity on desktop, tablet, and trackside mobile.
            </h1>
            <p className="mt-3 text-sm leading-relaxed text-ink-gray">
              Adapted directly from the KINETRA Android telemetry suite with crisp matte surfaces, structured data tables, keyboard-accessible dialogs, and multi-device responsiveness.
            </p>

            <div className="mt-6 grid grid-cols-2 gap-3 border-t border-surface-subtle pt-6 text-xs">
              <div>
                <div className="font-bold text-ink-primary">9 Accent Palettes</div>
                <div className="mt-0.5 text-ink-gray">
                  KINETRA Maroon default with light &amp; dark tokens
                </div>
              </div>
              <div>
                <div className="font-bold text-ink-primary">Role-Aware Routing</div>
                <div className="mt-0.5 text-ink-gray">
                  Public auth, Athlete workspace, and Organizer preview
                </div>
              </div>
            </div>

            <div className="mt-5 inline-flex items-center gap-2 text-xs font-medium text-ink-muted">
              <ShieldCheck size={15} className="text-brand-primary" />
              <span>Authenticated via KINETRA PHP REST session tokens</span>
            </div>
          </div>
        </section>

        {/* Focused Auth Card Column */}
        <section className="mx-auto w-full max-w-md lg:col-span-6 animate-k-fade-up">
          <div className="rounded-k-card border border-surface-border bg-surface-card p-6 sm:p-8 shadow-k-card">
            <div className="mb-5">
              <h2 className="text-2xl font-extrabold text-ink-primary">{title}</h2>
              <p className="mt-1 text-sm text-ink-gray">{subtitle}</p>
            </div>
            {children}
          </div>
        </section>
      </main>

      <ToastViewport />
    </div>
  );
}
