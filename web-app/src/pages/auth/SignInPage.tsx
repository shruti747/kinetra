import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { Lock, Mail } from 'lucide-react';
import { GoogleSignInButton } from '../../components/auth/GoogleSignInButton';
import {
  KinetraBanner,
  KinetraButton,
  KinetraInput,
} from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useDocumentTitle } from '../../hooks/useDocumentTitle';
import { AuthLayout } from '../../layouts';
import { ROUTE_PATHS } from '../../routes/routePaths';
import { normalizeAxiosError } from '../../services';
import { envConfig } from '../../utils/env';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function SignInPage() {
  useDocumentTitle(`Sign In — ${envConfig.appName}`);
  const { signIn, signInWithGoogle, authNotice, clearAuthNotice } = useAuth();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [emailError, setEmailError] = useState<string | null>(null);
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    clearAuthNotice();
    setSubmitError(null);

    const trimmedEmail = email.trim();
    let invalid = false;

    if (!trimmedEmail || !EMAIL_REGEX.test(trimmedEmail)) {
      setEmailError('Enter a valid email address.');
      invalid = true;
    } else {
      setEmailError(null);
    }

    if (!password) {
      setPasswordError('Password is required.');
      invalid = true;
    } else {
      setPasswordError(null);
    }

    if (invalid) return;

    setIsSubmitting(true);
    try {
      await signIn(trimmedEmail, password);
    } catch (err) {
      const normalized = normalizeAxiosError(err);
      setSubmitError(normalized.message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <AuthLayout
      title="Welcome back"
      subtitle="Sign in with your registered KINETRA athlete account."
    >
      <div className="space-y-4">
        {authNotice ? (
          <KinetraBanner tone="warning">{authNotice}</KinetraBanner>
        ) : null}

        {submitError ? (
          <KinetraBanner tone="error">{submitError}</KinetraBanner>
        ) : null}

        <form onSubmit={handleSubmit} noValidate className="space-y-4">
          <KinetraInput
            label="Email"
            type="email"
            autoComplete="email"
            placeholder="athlete@example.com"
            value={email}
            onChange={(e) => {
              setEmail(e.target.value);
              if (emailError) setEmailError(null);
            }}
            error={emailError}
            leadingIcon={<Mail size={15} />}
          />

          <div className="space-y-1.5">
            <KinetraInput
              label="Password"
              isPassword
              autoComplete="current-password"
              placeholder="Enter your password"
              value={password}
              onChange={(e) => {
                setPassword(e.target.value);
                if (passwordError) setPasswordError(null);
              }}
              error={passwordError}
              leadingIcon={<Lock size={15} />}
            />
            <div className="flex justify-end">
              <Link
                to={ROUTE_PATHS.FORGOT_PASSWORD}
                className="text-xs font-semibold text-brand-primary hover:underline"
              >
                Forgot password?
              </Link>
            </div>
          </div>

          <KinetraButton
            type="submit"
            fullWidth
            size="lg"
            loading={isSubmitting}
          >
            {isSubmitting ? 'Signing in...' : 'Sign In'}
          </KinetraButton>
        </form>

        <div className="flex items-center gap-3 py-0.5 text-[11px] font-bold uppercase tracking-[0.12em] text-ink-muted">
          <span className="h-px flex-1 bg-surface-border" />
          <span>or</span>
          <span className="h-px flex-1 bg-surface-border" />
        </div>

        <GoogleSignInButton
          buttonText="signin_with"
          disabled={isSubmitting}
          onCredential={async (idToken) => {
            clearAuthNotice();
            setSubmitError(null);
            await signInWithGoogle(idToken);
          }}
          onError={(msg) => setSubmitError(msg)}
        />

        <p className="pt-1 text-center text-xs text-ink-gray">
          Don&apos;t have an account?{' '}
          <Link
            to={ROUTE_PATHS.SIGN_UP}
            className="font-bold text-brand-primary hover:underline"
          >
            Create Account
          </Link>
        </p>
      </div>
    </AuthLayout>
  );
}
