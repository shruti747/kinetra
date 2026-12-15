import type { ReactNode } from 'react';
import { KinetraAtmosphereBackground } from '../components/KinetraAtmosphereBackground';
import { MobileBottomBar } from '../components/navigation/MobileBottomBar';
import { Navbar } from '../components/navigation/Navbar';
import { Sidebar } from '../components/navigation/Sidebar';
import { ToastViewport } from '../components/ui';
import { envConfig } from '../utils/env';

export function AppLayout({ children }: { children: ReactNode }) {
  return (
    <div className="relative flex min-h-screen bg-surface-canvas text-ink-primary">
      <KinetraAtmosphereBackground />
      <Sidebar />

      <div className="relative z-10 flex min-w-0 flex-1 flex-col overflow-x-hidden">
        <Navbar />

        <main className="mx-auto w-full max-w-[1320px] flex-1 px-4 py-7 sm:px-7 lg:px-10 pb-24 md:pb-10">
          <div className="animate-k-fade-up">{children}</div>
        </main>

        <footer className="hidden md:flex items-center justify-between border-t border-surface-border/70 bg-surface-nav/60 px-6 py-3 text-xs text-ink-muted backdrop-blur-sm">
          <span>
            {envConfig.appName} • Design System &amp; Layout Architecture
          </span>
          <span className="font-mono">
            Mode: {envConfig.mode} • API: {envConfig.apiBaseUrl}
          </span>
        </footer>
      </div>

      <MobileBottomBar />
      <ToastViewport />
    </div>
  );
}

export { AppLayout as MainLayout };
