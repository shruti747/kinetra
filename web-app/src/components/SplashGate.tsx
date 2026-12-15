import { Loader2 } from 'lucide-react';
import { KinetraEmblem } from './BrandLogo';

export function SplashGate({
  message = 'Verifying your session...',
}: {
  message?: string;
}) {
  return (
    <main
      aria-busy="true"
      aria-live="polite"
      className="flex min-h-screen flex-col items-center justify-center bg-[#0F1015] px-6 text-center text-white"
    >
      <div className="flex h-16 w-16 items-center justify-center rounded-2xl border border-zinc-800 bg-[#0A0A0A] shadow-lg">
        <KinetraEmblem size={36} color="#85002B" />
      </div>

      <div className="mt-5 text-2xl font-extrabold tracking-[0.26em]">
        KINETRA
      </div>
      <div className="mt-1.5 text-[11px] font-bold uppercase tracking-[0.16em] text-zinc-400">
        Precision Motion Telemetry
      </div>

      <Loader2 size={24} className="mt-7 animate-spin text-brand-maroon" />
      <p className="mt-3 text-xs text-zinc-400">{message}</p>
    </main>
  );
}
