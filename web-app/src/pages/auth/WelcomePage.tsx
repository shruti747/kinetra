import { useState } from 'react';
import { Link } from 'react-router-dom';
import { GoogleSignInButton } from '../../components/auth/GoogleSignInButton';
import { KinetraBanner, KinetraButton } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useDocumentTitle } from '../../hooks/useDocumentTitle';
import { AuthLayout } from '../../layouts';
import { ROUTE_PATHS } from '../../routes/routePaths';
import { envConfig } from '../../utils/env';

export function WelcomePage() {
  useDocumentTitle(`Welcome — ${envConfig.appName}`);
  const { signInWithGoogle } = useAuth();
  const [googleError, setGoogleError] = useState<string | null>(null);

  return (
    <AuthLayout
      title="Get started"
      subtitle="Create a new athlete account or sign in with your existing KINETRA credentials."
    >
      <div className="space-y-4">
        {googleError ? (
          <KinetraBanner tone="error">{googleError}</KinetraBanner>
        ) : null}

        <div className="space-y-2.5">
          <Link to={ROUTE_PATHS.SIGN_UP} className="block">
            <KinetraButton fullWidth size="lg">
              Create Account
            </KinetraButton>
          </Link>
          <Link to={ROUTE_PATHS.SIGN_IN} className="block">
            <KinetraButton variant="outline" fullWidth size="lg">
              Sign In
            </KinetraButton>
          </Link>
        </div>

        <div className="flex items-center gap-3 py-1 text-[11px] font-bold uppercase tracking-[0.12em] text-ink-muted">
          <span className="h-px flex-1 bg-surface-border" />
          <span>or</span>
          <span className="h-px flex-1 bg-surface-border" />
        </div>

        <GoogleSignInButton
          buttonText="continue_with"
          onCredential={async (idToken) => {
            setGoogleError(null);
            await signInWithGoogle(idToken);
          }}
          onError={(msg) => setGoogleError(msg)}
        />

        <p className="pt-1 text-center text-[11px] leading-relaxed text-ink-muted">
          Existing Android athletes can sign in directly with their registered email and password or Google account.
        </p>
      </div>
    </AuthLayout>
  );
}
