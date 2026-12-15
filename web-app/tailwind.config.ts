import type { Config } from 'tailwindcss';

export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        brand: {
          primary: 'rgb(var(--k-primary-rgb) / <alpha-value>)',
          secondary: 'rgb(var(--k-secondary-rgb) / <alpha-value>)',
          onPrimary: 'rgb(var(--k-on-primary-rgb) / <alpha-value>)',
          tint: 'rgb(var(--k-tint-rgb) / <alpha-value>)',
          maroon: '#85002B',
          wine: '#26000D',
          crimson: '#5E0017',
        },
        surface: {
          canvas: 'rgb(var(--k-bg-rgb) / <alpha-value>)',
          base: 'rgb(var(--k-surface-rgb) / <alpha-value>)',
          card: 'rgb(var(--k-card-rgb) / <alpha-value>)',
          elevated: 'rgb(var(--k-elevated-rgb) / <alpha-value>)',
          nav: 'rgb(var(--k-nav-bg-rgb) / <alpha-value>)',
          input: 'rgb(var(--k-input-bg-rgb) / <alpha-value>)',
          border: 'rgb(var(--k-border-rgb) / <alpha-value>)',
          subtle: 'rgb(var(--k-border-subtle-rgb) / <alpha-value>)',
        },
        ink: {
          primary: 'rgb(var(--k-text-primary-rgb) / <alpha-value>)',
          secondary: 'rgb(var(--k-text-secondary-rgb) / <alpha-value>)',
          gray: 'rgb(var(--k-text-gray-rgb) / <alpha-value>)',
          muted: 'rgb(var(--k-text-muted-rgb) / <alpha-value>)',
        },
        status: {
          success: 'rgb(var(--k-green-rgb) / <alpha-value>)',
          warning: 'rgb(var(--k-amber-rgb) / <alpha-value>)',
          danger: 'rgb(var(--k-red-rgb) / <alpha-value>)',
        },
      },
      fontFamily: {
        sans: [
          'Inter',
          '-apple-system',
          'BlinkMacSystemFont',
          '"Segoe UI"',
          'Roboto',
          'Helvetica',
          'Arial',
          'sans-serif',
        ],
        mono: [
          '"JetBrains Mono"',
          'ui-monospace',
          'SFMono-Regular',
          'Menlo',
          'Monaco',
          'Consolas',
          'monospace',
        ],
      },
      borderRadius: {
        'k-card': 'var(--k-radius-card)',
        'k-button': 'var(--k-radius-button)',
        'k-chip': 'var(--k-radius-chip)',
      },
      boxShadow: {
        'k-card': 'var(--k-shadow-card)',
        'k-elevated': 'var(--k-shadow-elevated)',
      },
      keyframes: {
        'k-fade-up': {
          '0%': { opacity: '0', transform: 'translateY(6px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        'k-dialog-in': {
          '0%': { opacity: '0', transform: 'scale(0.97) translateY(4px)' },
          '100%': { opacity: '1', transform: 'scale(1) translateY(0)' },
        },
        'k-toast-in': {
          '0%': { opacity: '0', transform: 'translateX(12px)' },
          '100%': { opacity: '1', transform: 'translateX(0)' },
        },
        'k-drawer-in': {
          '0%': { opacity: '0', transform: 'translateX(-16px)' },
          '100%': { opacity: '1', transform: 'translateX(0)' },
        },
      },
      animation: {
        'k-fade-up': 'k-fade-up 180ms cubic-bezier(0.16, 1, 0.3, 1) both',
        'k-dialog-in': 'k-dialog-in 180ms cubic-bezier(0.16, 1, 0.3, 1) both',
        'k-toast-in': 'k-toast-in 200ms cubic-bezier(0.16, 1, 0.3, 1) both',
        'k-drawer-in': 'k-drawer-in 200ms cubic-bezier(0.16, 1, 0.3, 1) both',
      },
    },
  },
  plugins: [],
} satisfies Config;
