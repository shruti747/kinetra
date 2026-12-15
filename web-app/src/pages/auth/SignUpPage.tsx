import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { Lock, Mail, User } from 'lucide-react';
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

export function SignUpPage() {
  useDocumentTitle(`Create Account — ${envConfig.appName}`);
  const { signUp, signInWithGoogle } = useAuth();

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');

  const [nameError, setNameError] = useState<string | null>(null);
  const [emailError, setEmailError] = useState<string | null>(null);
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const [confirmError, setConfirmError] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSubmitError(null);

    const trimmedName = name.trim();
    const trimmedEmail = email.trim();
    let invalid = false;

    if (trimmedName.length < 2 || trimmedName.length > 100) {
      setNameError('Enter your name (2 to 100 characters).');
      invalid = true;
    } else {
      setNameError(null);
    }

    if (!trimmedEmail || !EMAIL_REGEX.test(trimmedEmail)) {
      setEmailError('Enter a valid email address.');
      invalid = true;
    } else {
      setEmailError(null);
    }

    if (password.length < 8) {
      setPasswordError('Password must be at least 8 characters.');
      invalid = true;
    } else {
      setPasswordError(null);
    }

    if (confirmPassword !== password) {
      setConfirmError('Passwords do not match.');
      invalid = true;
    } else {
      setConfirmError(null);
    }

    if (invalid) return;

    setIsSubmitting(true);
    try {
      await signUp(trimmedName, trimmedEmail, password);
    } catch (err) {
      const normalized = normalizeAxiosError(err);
      setSubmitError(normalized.message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <AuthLayout
      title="Create athlete profile"
      subtitle="Register once to sync workouts, routes, clubs, and preferences across Android and Web."
    >
      <div className="space-y-4">
        {submitError ? (
          <KinetraBanner tone="error">{submitError}</KinetraBanner>
        ) : null}

        <form onSubmit={handleSubmit} noValidate className="space-y-3.5">
          <KinetraInput
            label="Full Name"
            autoComplete="name"
            placeholder="Alex Mercer"
            value={name}
            onChange={(e) => {
              setName(e.target.value);
              if (nameError) setNameError(null);
            }}
            error={nameError}
            leadingIcon={<User size={15} />}
          />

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

          <KinetraInput
            label="Password"
            isPassword
            autoComplete="new-password"
            placeholder="Minimum 8 characters"
            hint="Minimum 8 characters required by backend validation."
            value={password}
            onChange={(e) => {
              setPassword(e.target.value);
              if (passwordError) setPasswordError(null);
            }}
            error={passwordError}
            leadingIcon={<Lock size={15} />}
          />

          <KinetraInput
            label="Confirm Password"
            isPassword
            autoComplete="new-password"
            placeholder="Re-enter your password"
            value={confirmPassword}
            onChange={(e) => {
              setConfirmPassword(e.target.value);
              if (confirmError) setConfirmError(null);
            }}
            error={confirmError}
            leadingIcon={<Lock size={15} />}
          />

          <div className="pt-1">
            <KinetraButton
              type="submit"
              fullWidth
              size="lg"
              loading={isSubmitting}
            >
              {isSubmitting ? 'Creating account...' : 'Create Account'}
            </KinetraButton>
          </div>
        </form>

        <div className="flex items-center gap-3 py-0.5 text-[11px] font-bold uppercase tracking-[0.12em] text-ink-muted">
          <span className="h-px flex-1 bg-surface-border" />
          <span>or</span>
          <span className="h-px flex-1 bg-surface-border" />
        </div>

        <GoogleSignInButton
          buttonText="signup_with"
          disabled={isSubmitting}
          onCredential={async (idToken) => {
            setSubmitError(null);
            await signInWithGoogle(idToken);
          }}
          onError={(msg) => setSubmitError(msg)}
        />

        <p className="pt-1 text-center text-xs text-ink-gray">
          Already registered?{' '}
          <Link
            to={ROUTE_PATHS.SIGN_IN}
            className="font-bold text-brand-primary hover:underline"
          >
            Sign In
          </Link>
        </p>
      </div>
    </AuthLayout>
  );
}
