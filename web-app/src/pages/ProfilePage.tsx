import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  Award,
  Bell,
  Edit3,
  GraduationCap,
  Mail,
  MapPin,
  Phone,
  RefreshCw,
  Settings,
  Users,
  Watch,
} from 'lucide-react';
import {
  EmptyState,
  KinetraBadge,
  KinetraBanner,
  KinetraButton,
  KinetraCard,
  MetricCard,
  MetricCardSkeleton,
  SectionHeader,
  Skeleton,
} from '../components/ui';
import { OptimizedImage } from '../components/OptimizedImage';
import { useAuth } from '../context/AuthContext';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { ROUTE_PATHS } from '../routes/routePaths';
import {
  communityService,
  normalizeAxiosError,
  profileService,
} from '../services';
import type { AthleteProfileDto, UserProfile } from '../types/api';
import { envConfig } from '../utils/env';
import { formatDateShort, formatDistanceKm } from '../utils/formatters';
import { resolveMediaUrl } from '../utils/media';

export function ProfilePage() {
  useDocumentTitle(`Athlete Profile — ${envConfig.appName}`);
  const { user, updateUserProfileState } = useAuth();

  const [profile, setProfile] = useState<UserProfile | null>(user);
  const [athlete, setAthlete] = useState<AthleteProfileDto | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const loadProfile = useCallback(async () => {
    if (!user?.id) return;
    setIsLoading(true);
    setErrorMsg(null);

    const [pRes, aRes] = await Promise.allSettled([
      profileService.getProfile(user.id),
      communityService.getAthleteProfile(user.id),
    ]);

    if (pRes.status === 'fulfilled' && pRes.value.user) {
      setProfile(pRes.value.user);
      updateUserProfileState(pRes.value.user);
    } else if (pRes.status === 'rejected') {
      setErrorMsg(normalizeAxiosError(pRes.reason).message);
    }

    if (aRes.status === 'fulfilled' && aRes.value.athlete) {
      setAthlete(aRes.value.athlete);
    }

    setIsLoading(false);
  }, [updateUserProfileState, user?.id]);

  useEffect(() => {
    void loadProfile();
  }, [loadProfile]);

  const avatarUrl = resolveMediaUrl(profile?.profile_photo);
  const initials = (profile?.name || 'AT').slice(0, 2).toUpperCase();

  return (
    <div className="space-y-6">
      {errorMsg ? (
        <KinetraBanner
          tone="error"
          title="Could not refresh profile"
          action={
            <KinetraButton size="sm" variant="outline" onClick={() => void loadProfile()}>
              Retry
            </KinetraButton>
          }
        >
          {errorMsg}
        </KinetraBanner>
      ) : null}

      <KinetraCard padding="lg">
        <div className="flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4 min-w-0">
            <OptimizedImage
              src={avatarUrl}
              alt={profile?.name ?? 'Athlete'}
              className="h-20 w-20 shrink-0 rounded-2xl border border-surface-border object-cover"
              fallback={
                <div className="flex h-20 w-20 shrink-0 items-center justify-center rounded-2xl bg-brand-primary text-2xl font-extrabold text-brand-onPrimary">
                  {initials}
                </div>
              }
            />

            <div className="min-w-0">
              <div className="flex flex-wrap items-center gap-2">
                <h2 className="truncate text-2xl font-extrabold text-ink-primary">
                  {profile?.name ?? 'Athlete'}
                </h2>
                {athlete?.college_name ? (
                  <KinetraBadge
                    tone={
                      athlete.college_verification_status === 'verified'
                        ? 'success'
                        : 'brand'
                    }
                    icon={<GraduationCap size={12} />}
                  >
                    {athlete.college_name}
                  </KinetraBadge>
                ) : null}
              </div>

              <div className="mt-1 flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-ink-gray">
                <span className="inline-flex items-center gap-1">
                  <Mail size={13} /> {profile?.email}
                </span>
                <span className="inline-flex items-center gap-1">
                  <MapPin size={13} /> {profile?.location || 'Location not set'}
                </span>
                {profile?.phone ? (
                  <span className="inline-flex items-center gap-1">
                    <Phone size={13} /> {profile.phone}
                  </span>
                ) : null}
              </div>

              {profile?.bio ? (
                <p className="mt-2 max-w-2xl text-sm text-ink-secondary leading-relaxed">
                  {profile.bio}
                </p>
              ) : null}
            </div>
          </div>

          <div className="flex flex-wrap gap-2 shrink-0">
            <KinetraButton
              variant="outline"
              size="sm"
              leftIcon={<RefreshCw size={14} />}
              onClick={() => void loadProfile()}
            >
              Refresh
            </KinetraButton>
            <Link to={ROUTE_PATHS.EDIT_PROFILE}>
              <KinetraButton size="sm" leftIcon={<Edit3 size={14} />}>
                Edit Profile
              </KinetraButton>
            </Link>
          </div>
        </div>
      </KinetraCard>

      {isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCardSkeleton />
          <MetricCardSkeleton />
          <MetricCardSkeleton />
          <MetricCardSkeleton />
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCard
            label="Validated Workouts"
            value={athlete?.validated_workouts_count ?? 0}
            subtext="Verified & GPS/Wearable"
            icon={<Activity size={16} />}
          />
          <MetricCard
            label="Validated Distance"
            value={formatDistanceKm(athlete?.validated_total_km ?? 0)}
            unit="km"
            subtext="Verified community total"
            icon={<Award size={16} />}
          />
          <MetricCard
            label="Followers"
            value={athlete?.followers_count ?? 0}
            subtext={`${athlete?.following_count ?? 0} following`}
            icon={<Users size={16} />}
          />
          <MetricCard
            label="Active Clubs"
            value={athlete?.clubs?.length ?? 0}
            subtext={`Member since ${formatDateShort(profile?.created_at)}`}
            icon={<Users size={16} />}
          />
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="lg:col-span-7 space-y-4">
          <SectionHeader
            eyebrow="community_profile.php"
            title="Club Memberships"
            action={
              <Link
                to={ROUTE_PATHS.COMMUNITY}
                className="text-xs font-bold text-brand-primary hover:underline"
              >
                Explore Clubs
              </Link>
            }
          />

          <KinetraCard>
            {isLoading ? (
              <Skeleton className="h-24 w-full" />
            ) : !athlete?.clubs || athlete.clubs.length === 0 ? (
              <EmptyState
                title="No active clubs yet"
                description="Join a running, cycling, or campus club in the Community Hub."
                action={
                  <Link to={ROUTE_PATHS.COMMUNITY}>
                    <KinetraButton size="sm">Browse Clubs</KinetraButton>
                  </Link>
                }
                className="py-6"
              />
            ) : (
              <div className="grid gap-2.5 sm:grid-cols-2">
                {athlete.clubs.map((club) => (
                  <Link
                    key={club.id}
                    to={`/community/clubs/${club.id}`}
                    className="rounded-k-chip border border-surface-border bg-surface-base p-3.5 hover:border-brand-primary/50 transition-colors"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-bold text-sm text-ink-primary truncate">
                        {club.name}
                      </span>
                      <KinetraBadge size="sm" tone="brand">
                        {club.role}
                      </KinetraBadge>
                    </div>
                    <div className="mt-1 text-xs text-ink-gray">{club.category}</div>
                  </Link>
                ))}
              </div>
            )}
          </KinetraCard>
        </div>

        <div className="lg:col-span-5 space-y-4">
          <SectionHeader eyebrow="Preferences & Tools" title="Account Actions" />
          <KinetraCard className="space-y-3">
            <div className="text-xs text-ink-gray">
              <strong>Preferred Sports:</strong> {profile?.preferred_sports || 'Not specified'}
            </div>
            <div className="text-xs text-ink-gray">
              <strong>Default Activity Visibility:</strong>{' '}
              <span className="capitalize">
                {athlete?.preferences?.default_activity_visibility ?? 'private'}
              </span>
            </div>

            <div className="grid grid-cols-2 gap-2.5 pt-2">
              <Link to={ROUTE_PATHS.EDIT_PROFILE}>
                <KinetraButton variant="outline" size="sm" fullWidth leftIcon={<Edit3 size={14} />}>
                  Edit Profile
                </KinetraButton>
              </Link>
              <Link to={ROUTE_PATHS.SETTINGS}>
                <KinetraButton variant="outline" size="sm" fullWidth leftIcon={<Settings size={14} />}>
                  Account Settings
                </KinetraButton>
              </Link>
              <Link to={ROUTE_PATHS.NOTIFICATIONS}>
                <KinetraButton variant="outline" size="sm" fullWidth leftIcon={<Bell size={14} />}>
                  Notifications
                </KinetraButton>
              </Link>
              <Link to={ROUTE_PATHS.CONNECTED_DEVICES}>
                <KinetraButton variant="outline" size="sm" fullWidth leftIcon={<Watch size={14} />}>
                  Devices
                </KinetraButton>
              </Link>
            </div>
          </KinetraCard>
        </div>
      </div>
    </div>
  );
}
