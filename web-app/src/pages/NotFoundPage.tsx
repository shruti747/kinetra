import { Link } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { KinetraButton, KinetraCard } from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import { ROUTE_PATHS } from '../routes/routePaths';
import { envConfig } from '../utils/env';

export function NotFoundPage() {
  useDocumentTitle(`404 — ${envConfig.appName}`);

  return (
    <KinetraCard padding="lg" className="mx-auto max-w-lg text-center">
      <div className="k-tabular text-4xl font-extrabold text-brand-primary">404</div>
      <h2 className="mt-2 text-lg font-bold text-ink-primary">
        Page not found in KINETRA Web
      </h2>
      <p className="mt-1.5 text-sm text-ink-gray">
        Verify the URL or return to the main workspace layout.
      </p>
      <div className="mt-5 flex justify-center">
        <Link to={ROUTE_PATHS.HOME}>
          <KinetraButton variant="primary" leftIcon={<ArrowLeft size={14} />}>
            Return to Home
          </KinetraButton>
        </Link>
      </div>
    </KinetraCard>
  );
}
