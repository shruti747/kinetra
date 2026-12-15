import { useState, type FormEvent } from 'react';
import { CheckCircle2, KeyRound, Lock, ShieldCheck } from 'lucide-react';
import {
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
} from '../ui';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../hooks/useToast';
import { authService, normalizeAxiosError } from '../../services';
import { GoogleSignInButton } from './GoogleSignInButton';

export function AccountSecurityCard() {
  const { user, updateUserProfileState } = useAuth();
  const toast = useToast();

  const authProvider = user?.auth_provider ?? 'local';
  const hasPassword =
    typeof user?.has_password === 'boolean'
      ? user.has_password
      : authProvider !== 'google';
  const isGoogleOnly = authProvider === 'google' && !hasPassword;

  const [isSettingPassword, setIsSettingPassword] = useState(false);
  const [googleIdToken, setGoogleIdToken] = useState<string | null>(null);
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const [confirmError, setConfirmError] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const resetForm = () => {
    setIsSettingPassword(false);
    setGoogleIdToken(null);
    setNewPassword('');
    setConfirmPassword('');
    setPasswordError(null);
    setConfirmError(null);
    setSubmitError(null);
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSubmitError(null);

    if (!googleIdToken) {
      setSubmitError(
        'Please verify your Google account first before creating a password.',
      );
      return;
    }

    let invalid = false;
    if (newPassword.length < 8 || newPassword.length > 255) {
      setPasswordError('Password must be between 8 and 255 characters.');
      invalid = true;
    } else {
      setPasswordError(null);
    }

    if (confirmPassword !== newPassword) {
      setConfirmError('Passwords do not match.');
      invalid = true;
    } else {
      setConfirmError(null);
    }

    if (invalid) return;

    setIsSubmitting(true);
    try {
      const res = await authService.setPassword({
        google_id_token: googleIdToken,
        new_password: newPassword,
        confirm_password: confirmPassword,
      });

      if (!res.success || !res.user) {
        throw new Error(res.message ?? 'Could not set account password.');
      }

      updateUserProfileState(res.user);
      resetForm();
      toast.success(
        'Password set',
        'You can now sign in with email and password or Google.',
      );
    } catch (err) {
      const normalized = normalizeAxiosError(err);
      setSubmitError(normalized.message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <KinetraCard padding="lg" className="space-y-4">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <ShieldCheck size={17} className="text-brand-primary" />
            <h3 className="text-base font-bold text-ink-primary">
              Security &amp; Sign-In Methods
            </h3>
            <KinetraBadge
              tone={
                authProvider === 'hybrid'
                  ? 'success'
                  : isGoogleOnly
                    ? 'brand'
                    : 'neutral'
              }
            >
              {authProvider === 'hybrid'
                ? 'Google + Password (Hybrid)'
                : isGoogleOnly
                  ? 'Google Sign-In Only'
                  : 'Email & Password'}
            </KinetraBadge>
          </div>
          <p className="mt-1 text-xs text-ink-gray">
            {isGoogleOnly
              ? 'Your account was created with Google Sign-In. Set a KINETRA password to also sign in with email and password.'
              : authProvider === 'hybrid'
                ? 'Both Google Sign-In and email/password authentication are active on this account.'
                : 'Standard email and password authentication is active on this account.'}
          </p>
        </div>

        {isGoogleOnly && !isSettingPassword ? (
          <KinetraButton
            size="sm"
            variant="outline"
            leftIcon={<KeyRound size={14} />}
            onClick={() => setIsSettingPassword(true)}
          >
            Set Password
          </KinetraButton>
        ) : null}
      </div>

      {isGoogleOnly && isSettingPassword ? (
        <div className="rounded-k-card border border-surface-border bg-surface-base p-4 space-y-4">
          {submitError ? (
            <KinetraBanner tone="error">{submitError}</KinetraBanner>
          ) : null}

          <div className="space-y-2">
            <div className="k-eyebrow">Step 1 · Verify Account Ownership</div>
            {googleIdToken ? (
              <div className="flex items-center justify-between gap-2 rounded-k-input border border-status-success/30 bg-status-success/10 px-3 py-2 text-xs text-status-success">
                <span className="inline-flex items-center gap-1.5 font-semibold">
                  <CheckCircle2 size={14} />
                  Google ownership verified for {user?.email}
                </span>
                <button
                  type="button"
                  className="underline hover:no-underline"
                  onClick={() => setGoogleIdToken(null)}
                >
                  Re-verify
                </button>
              </div>
            ) : (
              <div className="space-y-2">
                <p className="text-xs text-ink-gray">
                  Re-authenticate with your linked Google account ({user?.email}) before creating a password.
                </p>
                <div className="max-w-xs">
                  <GoogleSignInButton
                    buttonText="continue_with"
                    onCredential={async (token) => {
                      setSubmitError(null);
                      setGoogleIdToken(token);
                    }}
                    onError={(msg) => setSubmitError(msg)}
                  />
                </div>
              </div>
            )}
          </div>

          <form onSubmit={handleSubmit} noValidate className="space-y-3">
            <div className="k-eyebrow">Step 2 · Create KINETRA Password</div>
            <div className="grid gap-3 sm:grid-cols-2">
              <KinetraInput
                label="New Password"
                isPassword
                autoComplete="new-password"
                placeholder="Minimum 8 characters"
                value={newPassword}
                onChange={(e) => {
                  setNewPassword(e.target.value);
                  if (passwordError) setPasswordError(null);
                }}
                error={passwordError}
                leadingIcon={<Lock size={15} />}
              />
              <KinetraInput
                label="Confirm Password"
                isPassword
                autoComplete="new-password"
                placeholder="Re-enter new password"
                value={confirmPassword}
                onChange={(e) => {
                  setConfirmPassword(e.target.value);
                  if (confirmError) setConfirmError(null);
                }}
                error={confirmError}
                leadingIcon={<Lock size={15} />}
              />
            </div>

            <div className="flex flex-wrap items-center justify-end gap-2 pt-1">
              <KinetraButton
                type="button"
                variant="ghost"
                size="sm"
                disabled={isSubmitting}
                onClick={resetForm}
              >
                Cancel
              </KinetraButton>
              <KinetraButton
                type="submit"
                size="sm"
                loading={isSubmitting}
                disabled={!googleIdToken || isSubmitting}
                leftIcon={<KeyRound size={14} />}
              >
                {isSubmitting ? 'Saving Password...' : 'Save Password'}
              </KinetraButton>
            </div>
          </form>
        </div>
      ) : null}
    </KinetraCard>
  );
}
