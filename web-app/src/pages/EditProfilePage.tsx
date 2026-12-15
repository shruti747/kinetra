import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, Image as ImageIcon, Mail, MapPin, Phone, Save, User } from 'lucide-react';
import {
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  KinetraInput,
  KinetraSelect,
  KinetraTextarea,
  Skeleton,
} from '../components/ui';
import { OptimizedImage } from '../components/OptimizedImage';
import { useAuth } from '../context/AuthContext';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { useToast } from '../hooks/useToast';
import { ROUTE_PATHS } from '../routes/routePaths';
import {
  communityService,
  normalizeAxiosError,
  profileService,
} from '../services';
import { envConfig } from '../utils/env';
import { resolveMediaUrl } from '../utils/media';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function EditProfilePage() {
  useDocumentTitle(`Edit Profile — ${envConfig.appName}`);
  const { user, updateUserProfileState } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();

  const [isLoading, setIsLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const [name, setName] = useState(user?.name ?? '');
  const [email, setEmail] = useState(user?.email ?? '');
  const [phone, setPhone] = useState(user?.phone ?? '');
  const [location, setLocation] = useState(user?.location ?? 'London, UK');
  const [preferredSports, setPreferredSports] = useState(
    user?.preferred_sports ?? 'Running · Cycling',
  );
  const [bio, setBio] = useState(user?.bio ?? '');
  const [profilePhoto, setProfilePhoto] = useState(user?.profile_photo ?? '');

  const [collegeName, setCollegeName] = useState('');
  const [defaultVisibility, setDefaultVisibility] = useState('private');
  const [notifyClubRequests, setNotifyClubRequests] = useState(true);
  const [notifySocial, setNotifySocial] = useState(true);
  const [notifyChallenges, setNotifyChallenges] = useState(true);
  const [notifyLeaderboard, setNotifyLeaderboard] = useState(true);

  const [nameError, setNameError] = useState<string | null>(null);
  const [emailError, setEmailError] = useState<string | null>(null);

  useEffect(() => {
    if (!user?.id) return;
    let active = true;

    async function load() {
      setIsLoading(true);
      const [pRes, aRes] = await Promise.allSettled([
        profileService.getProfile(user!.id),
        communityService.getAthleteProfile(user!.id),
      ]);

      if (!active) return;

      if (pRes.status === 'fulfilled' && pRes.value.user) {
        const u = pRes.value.user;
        setName(u.name ?? '');
        setEmail(u.email ?? '');
        setPhone(u.phone ?? '');
        setLocation(u.location ?? 'London, UK');
        setPreferredSports(u.preferred_sports ?? 'Running · Cycling');
        setBio(u.bio ?? '');
        setProfilePhoto(u.profile_photo ?? '');
      }

      if (aRes.status === 'fulfilled' && aRes.value.athlete) {
        const a = aRes.value.athlete;
        setCollegeName(a.college_name ?? '');
        if (a.preferences) {
          setDefaultVisibility(a.preferences.default_activity_visibility);
          setNotifyClubRequests(a.preferences.notify_club_requests);
          setNotifySocial(a.preferences.notify_social_interactions);
          setNotifyChallenges(a.preferences.notify_challenges);
          setNotifyLeaderboard(a.preferences.notify_leaderboard);
        }
      }

      setIsLoading(false);
    }

    void load();
    return () => {
      active = false;
    };
  }, [user]);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!user?.id) return;
    setSubmitError(null);

    const trimmedName = name.trim();
    const trimmedEmail = email.trim().toLowerCase();
    let invalid = false;

    if (!trimmedName) {
      setNameError('Athlete name cannot be empty.');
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

    if (invalid) return;

    setIsSaving(true);
    try {
      const [profileRes] = await Promise.all([
        profileService.updateProfile({
          user_id: user.id,
          name: trimmedName,
          email: trimmedEmail,
          phone: phone.trim(),
          bio: bio.trim(),
          location: location.trim(),
          preferred_sports: preferredSports.trim(),
          profile_photo: profilePhoto.trim(),
        }),
        communityService.updateCommunityPrefs({
          college_name: collegeName.trim(),
          default_activity_visibility: defaultVisibility,
          notify_club_requests: notifyClubRequests,
          notify_social_interactions: notifySocial,
          notify_challenges: notifyChallenges,
          notify_leaderboard: notifyLeaderboard,
        }),
      ]);

      if (profileRes.user) {
        updateUserProfileState(profileRes.user);
      }
      toast.success('Profile Updated', 'Your athlete profile and preferences were saved.');
      navigate(ROUTE_PATHS.PROFILE);
    } catch (err) {
      setSubmitError(normalizeAxiosError(err).message);
    } finally {
      setIsSaving(false);
    }
  };

  const previewAvatar = resolveMediaUrl(profilePhoto);

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div className="flex items-center justify-between">
        <Link to={ROUTE_PATHS.PROFILE}>
          <KinetraButton variant="ghost" size="sm" leftIcon={<ArrowLeft size={14} />}>
            Back to Profile
          </KinetraButton>
        </Link>
      </div>

      {submitError ? (
        <KinetraBanner tone="error">{submitError}</KinetraBanner>
      ) : null}

      <KinetraCard padding="lg">
        {isLoading ? (
          <div className="space-y-4">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-24 w-full" />
          </div>
        ) : (
          <form onSubmit={handleSubmit} noValidate className="space-y-5">
            <div className="flex items-center gap-4 border-b border-surface-subtle pb-4">
              <OptimizedImage
                src={previewAvatar}
                alt="Avatar preview"
                className="h-14 w-14 rounded-xl border border-surface-border object-cover"
                fallback={
                  <div className="flex h-14 w-14 items-center justify-center rounded-xl bg-brand-primary text-lg font-bold text-brand-onPrimary">
                    {(name || 'AT').slice(0, 2).toUpperCase()}
                  </div>
                }
              />
              <div className="text-xs text-ink-gray">
                <div className="font-bold text-ink-primary">Profile Photo URL</div>
                <p>
                  Current PHP backend stores <code>profile_photo</code> as an image URL string; binary file upload requires a backend <code>$_FILES</code> endpoint.
                </p>
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <KinetraInput
                label="Full Name"
                value={name}
                onChange={(e) => {
                  setName(e.target.value);
                  if (nameError) setNameError(null);
                }}
                error={nameError}
                leadingIcon={<User size={15} />}
              />
              <KinetraInput
                label="Email Address"
                type="email"
                value={email}
                onChange={(e) => {
                  setEmail(e.target.value);
                  if (emailError) setEmailError(null);
                }}
                error={emailError}
                leadingIcon={<Mail size={15} />}
              />
              <KinetraInput
                label="Phone"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="+44 7700 900000"
                leadingIcon={<Phone size={15} />}
              />
              <KinetraInput
                label="Location"
                value={location}
                onChange={(e) => setLocation(e.target.value)}
                placeholder="London, UK"
                leadingIcon={<MapPin size={15} />}
              />
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <KinetraInput
                label="Preferred Sports"
                value={preferredSports}
                onChange={(e) => setPreferredSports(e.target.value)}
                placeholder="Running · Cycling"
              />
              <KinetraInput
                label="Profile Photo URL"
                value={profilePhoto}
                onChange={(e) => setProfilePhoto(e.target.value)}
                placeholder="https://example.com/avatar.jpg"
                leadingIcon={<ImageIcon size={15} />}
              />
            </div>

            <KinetraTextarea
              label="Bio"
              rows={3}
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              placeholder="Tell fellow athletes about your training focus..."
            />

            <div className="border-t border-surface-subtle pt-4 space-y-4">
              <div className="k-eyebrow">Community &amp; Privacy Settings</div>
              <div className="grid gap-4 sm:grid-cols-2">
                <KinetraInput
                  label="College / University"
                  value={collegeName}
                  onChange={(e) => setCollegeName(e.target.value)}
                  placeholder="Optional campus affiliation"
                />
                <KinetraSelect
                  label="Default Activity Visibility"
                  value={defaultVisibility}
                  onChange={(e) => setDefaultVisibility(e.target.value)}
                  options={[
                    { value: 'private', label: 'Only Me (Private)' },
                    { value: 'friends', label: 'Followers & Friends' },
                    { value: 'club', label: 'Club Members' },
                    { value: 'public', label: 'Public Community' },
                  ]}
                />
              </div>

              <div className="grid gap-2.5 sm:grid-cols-2 text-xs text-ink-secondary">
                <label className="flex items-center gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={notifyClubRequests}
                    onChange={(e) => setNotifyClubRequests(e.target.checked)}
                    className="accent-brand-primary"
                  />
                  <span>Club membership request alerts</span>
                </label>
                <label className="flex items-center gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={notifySocial}
                    onChange={(e) => setNotifySocial(e.target.checked)}
                    className="accent-brand-primary"
                  />
                  <span>Kudos &amp; comment alerts</span>
                </label>
                <label className="flex items-center gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={notifyChallenges}
                    onChange={(e) => setNotifyChallenges(e.target.checked)}
                    className="accent-brand-primary"
                  />
                  <span>Challenge milestones</span>
                </label>
                <label className="flex items-center gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={notifyLeaderboard}
                    onChange={(e) => setNotifyLeaderboard(e.target.checked)}
                    className="accent-brand-primary"
                  />
                  <span>Leaderboard rank updates</span>
                </label>
              </div>
            </div>

            <div className="flex justify-end gap-2.5 pt-2">
              <Link to={ROUTE_PATHS.PROFILE}>
                <KinetraButton variant="outline">Cancel</KinetraButton>
              </Link>
              <KinetraButton
                type="submit"
                loading={isSaving}
                leftIcon={<Save size={15} />}
              >
                {isSaving ? 'Saving...' : 'Save Changes'}
              </KinetraButton>
            </div>
          </form>
        )}
      </KinetraCard>
    </div>
  );
}
