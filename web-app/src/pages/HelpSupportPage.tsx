import { Link } from 'react-router-dom';
import { HelpCircle, Map, Shield, Watch } from 'lucide-react';
import { KinetraButton, KinetraCard, SectionHeader } from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { ROUTE_PATHS } from '../routes/routePaths';
import { envConfig } from '../utils/env';

const HELP_TOPICS = [
  {
    icon: Watch,
    title: 'Wearable & Activity Sync',
    body: 'Workouts synced from Android Health Connect, BLE sensors, or Huawei Health appear in Workout History and Connected Devices via activities_get.php. Native BLE/Health Connect hardware pairing runs on Android devices only.',
  },
  {
    icon: Map,
    title: 'Route Planning & Elevation',
    body: 'Search locations via OpenRouteService/Nominatim geocoding (route_geocode.php), calculate point-to-point or round-trip loops (route_directions.php), and save favorites to routes_sync.php.',
  },
  {
    icon: Shield,
    title: 'Community Privacy & Safety',
    body: 'Control default activity visibility (private, friends, club, public) in Edit Profile. You can report content or block/unblock users via community_social.php.',
  },
  {
    icon: HelpCircle,
    title: 'Cross-Device Account Access',
    body: 'Your web session shares the exact same MySQL users, auth_tokens, and user_appearance tables as the KINETRA Android app.',
  },
];

export function HelpSupportPage() {
  useDocumentTitle(`Help & Support — ${envConfig.appName}`);

  return (
    <div className="space-y-6">
      <SectionHeader
        eyebrow="KINETRA Guide"
        title="Help & Platform Capabilities"
        action={
          <Link to={ROUTE_PATHS.SETTINGS}>
            <KinetraButton size="sm" variant="outline">
              Open Settings
            </KinetraButton>
          </Link>
        }
      />

      <div className="grid gap-4 md:grid-cols-2">
        {HELP_TOPICS.map((topic) => {
          const Icon = topic.icon;
          return (
            <KinetraCard key={topic.title} padding="md">
              <div className="flex items-start gap-3">
                <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand-tint text-brand-primary">
                  <Icon size={18} />
                </div>
                <div>
                  <h3 className="text-sm font-bold text-ink-primary">{topic.title}</h3>
                  <p className="mt-1 text-xs leading-relaxed text-ink-gray">
                    {topic.body}
                  </p>
                </div>
              </div>
            </KinetraCard>
          );
        })}
      </div>
    </div>
  );
}
