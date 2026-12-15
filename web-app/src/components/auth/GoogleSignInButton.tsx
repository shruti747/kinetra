import { useEffect, useRef, useState } from 'react';
import { Loader2 } from 'lucide-react';
import { normalizeAxiosError } from '../../services';
import { envConfig } from '../../utils/env';

const GSI_SCRIPT_SRC = 'https://accounts.google.com/gsi/client';

let gsiScriptPromise: Promise<void> | null = null;

function loadGoogleIdentityScript(): Promise<void> {
  if (typeof window === 'undefined') {
    return Promise.reject(new Error('Google Sign-In requires a browser window.'));
  }
  if (window.google?.accounts?.id) {
    return Promise.resolve();
  }
  if (gsiScriptPromise) {
    return gsiScriptPromise;
  }

  gsiScriptPromise = new Promise<void>((resolve, reject) => {
    const existing = document.querySelector<HTMLScriptElement>(
      `script[src="${GSI_SCRIPT_SRC}"]`,
    );
    if (existing) {
      if (window.google?.accounts?.id) {
        resolve();
        return;
      }
      existing.addEventListener('load', () => resolve(), { once: true });
      existing.addEventListener(
        'error',
        () => {
          gsiScriptPromise = null;
          reject(new Error('Failed to load Google Sign-In script.'));
        },
        { once: true },
      );
      return;
    }

    const script = document.createElement('script');
    script.src = GSI_SCRIPT_SRC;
    script.async = true;
    script.defer = true;
    script.onload = () => resolve();
    script.onerror = () => {
      gsiScriptPromise = null;
      reject(new Error('Failed to load Google Sign-In script.'));
    };
    document.head.appendChild(script);
  });

  return gsiScriptPromise;
}

interface GoogleSignInButtonProps {
  buttonText?: 'signin_with' | 'signup_with' | 'continue_with';
  disabled?: boolean;
  onCredential: (idToken: string) => Promise<void>;
  onError: (message: string) => void;
}

export function GoogleSignInButton({
  buttonText = 'continue_with',
  disabled = false,
  onCredential,
  onError,
}: GoogleSignInButtonProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const onCredentialRef = useRef(onCredential);
  const onErrorRef = useRef(onError);
  onCredentialRef.current = onCredential;
  onErrorRef.current = onError;

  const [isScriptReady, setIsScriptReady] = useState(false);
  const [isVerifying, setIsVerifying] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);

  const clientId = envConfig.googleClientId;

  useEffect(() => {
    if (!clientId) {
      return;
    }

    let cancelled = false;

    async function initGoogleButton() {
      try {
        await loadGoogleIdentityScript();
        if (cancelled) return;

        const gsi = window.google?.accounts?.id;
        if (!gsi || !containerRef.current) {
          throw new Error('Google Identity Services failed to initialize.');
        }

        gsi.initialize({
          client_id: clientId,
          callback: async (response) => {
            if (!response.credential) {
              onErrorRef.current('Google did not return an ID token.');
              return;
            }
            setIsVerifying(true);
            try {
              await onCredentialRef.current(response.credential);
            } catch (err) {
              const normalized = normalizeAxiosError(err);
              onErrorRef.current(normalized.message);
            } finally {
              if (!cancelled) {
                setIsVerifying(false);
              }
            }
          },
          context:
            buttonText === 'signup_with'
              ? 'signup'
              : buttonText === 'signin_with'
                ? 'signin'
                : 'use',
        });

        const container = containerRef.current;
        container.innerHTML = '';
        const targetWidth = Math.max(
          240,
          Math.min(400, Math.floor(container.getBoundingClientRect().width) || 340),
        );

        gsi.renderButton(container, {
          type: 'standard',
          theme: 'outline',
          size: 'large',
          text: buttonText,
          shape: 'pill',
          logo_alignment: 'left',
          width: targetWidth,
        });

        setLoadError(null);
        setIsScriptReady(true);
      } catch (err) {
        if (!cancelled) {
          setLoadError(
            err instanceof Error
              ? err.message
              : 'Unable to load Google Sign-In.',
          );
        }
      }
    }

    void initGoogleButton();

    return () => {
      cancelled = true;
    };
  }, [buttonText, clientId]);

  if (!clientId) {
    return (
      <div
        role="status"
        className="rounded-k-input border border-dashed border-surface-border bg-surface-base px-3.5 py-2.5 text-center text-xs text-ink-muted"
      >
        Google Sign-In requires <code className="font-mono text-ink-primary">VITE_GOOGLE_CLIENT_ID</code> in{' '}
        <code className="font-mono text-ink-primary">web-app/.env</code>.
      </div>
    );
  }

  if (loadError) {
    return (
      <div
        role="alert"
        className="rounded-k-input border border-status-error/30 bg-status-error/5 px-3.5 py-2.5 text-center text-xs text-status-error"
      >
        {loadError}
      </div>
    );
  }

  return (
    <div className="relative w-full">
      <div
        ref={containerRef}
        className={`flex min-h-[44px] w-full items-center justify-center overflow-hidden rounded-full transition-opacity ${
          disabled || isVerifying ? 'pointer-events-none opacity-60' : ''
        }`}
      />
      {(!isScriptReady || isVerifying) && (
        <div className="mt-1.5 flex items-center justify-center gap-1.5 text-xs text-ink-muted">
          <Loader2 size={13} className="animate-spin" />
          <span>
            {isVerifying
              ? 'Verifying Google account with KINETRA...'
              : 'Loading Google Sign-In...'}
          </span>
        </div>
      )}
    </div>
  );
}
