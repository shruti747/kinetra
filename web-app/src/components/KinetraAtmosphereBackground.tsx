import { useAppStore } from '../hooks/useAppStore';

/**
 * Shared layered background atmosphere reproducing KINETRA's Android dark maroon & black
 * visual identity (and soft blush in Light mode) using restrained radial lighting and
 * low-intensity curved SVG waves.
 */
export function KinetraAtmosphereBackground() {
  const { isDark } = useAppStore();

  return (
    <div
      aria-hidden="true"
      className="pointer-events-none fixed inset-0 z-0 overflow-hidden select-none"
    >
      {/* Top-right soft burgundy/brand radial glow */}
      <div
        className="absolute -top-40 -right-32 h-[540px] w-[540px] rounded-full blur-3xl"
        style={{
          background: isDark
            ? 'radial-gradient(circle, rgba(133, 0, 43, 0.22) 0%, rgba(38, 0, 13, 0.10) 48%, transparent 74%)'
            : 'radial-gradient(circle, rgba(133, 0, 43, 0.08) 0%, rgba(216, 121, 157, 0.05) 50%, transparent 75%)',
        }}
      />

      {/* Bottom-left deep wine radial depth */}
      <div
        className="absolute -bottom-48 -left-32 h-[580px] w-[580px] rounded-full blur-3xl"
        style={{
          background: isDark
            ? 'radial-gradient(circle, rgba(38, 0, 13, 0.42) 0%, rgba(133, 0, 43, 0.10) 52%, transparent 76%)'
            : 'radial-gradient(circle, rgba(216, 121, 157, 0.10) 0%, rgba(255, 240, 244, 0.25) 55%, transparent 78%)',
        }}
      />

      {/* Subtle flowing curved wave ribbons inspired by KINETRA Android Home */}
      <svg
        className="absolute inset-0 h-full w-full"
        viewBox="0 0 1440 900"
        preserveAspectRatio="none"
        fill="none"
      >
        <path
          d="M-60 220 C 260 110, 560 340, 920 210 C 1180 115, 1340 160, 1520 90"
          stroke={isDark ? 'rgba(163, 21, 70, 0.14)' : 'rgba(133, 0, 43, 0.06)'}
          strokeWidth="1.5"
        />
        <path
          d="M-80 265 C 240 165, 580 390, 950 255 C 1210 160, 1360 210, 1520 140"
          stroke={isDark ? 'rgba(216, 121, 157, 0.08)' : 'rgba(133, 0, 43, 0.04)'}
          strokeWidth="1"
        />
        <path
          d="M-60 690 C 320 560, 720 820, 1120 650 C 1280 580, 1390 610, 1520 560"
          stroke={isDark ? 'rgba(133, 0, 43, 0.16)' : 'rgba(133, 0, 43, 0.05)'}
          strokeWidth="1.75"
        />
        <path
          d="M-60 735 C 330 615, 730 860, 1130 695 C 1290 630, 1400 655, 1520 610"
          stroke={isDark ? 'rgba(216, 121, 157, 0.07)' : 'rgba(133, 0, 43, 0.03)'}
          strokeWidth="1"
        />
      </svg>
    </div>
  );
}
