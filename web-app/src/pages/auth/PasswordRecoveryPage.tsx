import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Mail } from 'lucide-react';
import {
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraInput,
} from '../../components/ui';
import { useDocumentTitle } from '../../hooks/useDocumentTitle';
import { AuthLayout } from '../../layouts';
import { ROUTE_PATHS } from '../../routes/routePaths';
import { envConfig } from '../../utils/env';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function PasswordRecoveryPage() {
  useDocumentTitle(`Password Recovery — ${envConfig.appName}`);
  const [email, setEmail] = useState('');
  const [emailError, setEmailError] = useState<string | null>(null);
  const [previewEmail, setPreviewEmail] = useState<string | null>(null);

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const trimmed = email.trim();
    if (!trimmed || !EMAIL_REGEX.test(trimmed)) {
      setEmailError('Enter a valid email address.');
      return;
    }
    setEmailError(null);
    setPreviewEmail(trimmed);
  };

  return (
    <AuthLayout
      title="Reset. Refocus."
      subtitle="Enter your email address to preview KINETRA account recovery instructions."
    >
      <div className="space-y-4">
        <KinetraBadge tone="warning">Frontend Preview Only</KinetraBadge>

        <KinetraBanner tone="warning">
          Password reset emails and OTP verification are not implemented on the PHP backend. Submitting this form previews the Android recovery flow locally without sending emails or modifying database records.
        </KinetraBanner>

        {previewEmail ? (
          <div className="space-y-4">
            <KinetraBanner tone="info">
              <div className="flex items-center gap-1.5 font-bold mb-1">
                <CheckCircle2 size={14} /> Local Preview Complete
              </div>
              Recovery flow previewed for <strong>{previewEmail}</strong>. No backend request was executed.
            </KinetraBanner>

            <Link to={ROUTE_PATHS.SIGN_IN} className="block">
              <KinetraButton fullWidth size="lg">
                Return to Sign In
              </KinetraButton>
            </Link>
            <KinetraButton
              variant="outline"
              fullWidth
              onClick={() => setPreviewEmail(null)}
            >
              Try Another Email
            </KinetraButton>
          </div>
        ) : (
          <form onSubmit={handleSubmit} noValidate className="space-y-4">
            <KinetraInput
              label="Registered Email"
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

            <KinetraButton type="submit" fullWidth size="lg">
              Preview Recovery Flow
            </KinetraButton>

            <p className="text-center text-xs text-ink-gray">
              Remembered your password?{' '}
              <Link
                to={ROUTE_PATHS.SIGN_IN}
                className="font-bold text-brand-primary hover:underline"
              >
                Back to Sign In
              </Link>
            </p>
          </form>
        )}
      </div>
    </AuthLayout>
  );
}
