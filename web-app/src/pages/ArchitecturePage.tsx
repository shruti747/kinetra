import { FolderTree } from 'lucide-react';
import { KinetraBadge, KinetraCard, SectionHeader } from '../components/ui';
import { useDocumentTitle } from '../hooks/useDocumentTitle';
import type { DirectoryEntry } from '../types/common';
import { envConfig } from '../utils/env';

const ARCHITECTURE_FOLDERS: DirectoryEntry[] = [
  { folder: 'src/theme/', purpose: 'Design tokens, surface palettes, 9 accent presets & typography specs', exampleFile: 'designTokens.ts' },
  { folder: 'src/components/ui/', purpose: 'Buttons, Inputs, Cards, DataTable, ModalDialog, Skeleton, Toasts, Badges', exampleFile: 'Table.tsx' },
  { folder: 'src/components/navigation/', purpose: 'Desktop collapsible Sidebar, sticky Navbar, floating MobileBottomBar', exampleFile: 'Sidebar.tsx' },
  { folder: 'src/layouts/', purpose: 'Responsive MainLayout / AppLayout and split editorial AuthLayout', exampleFile: 'AuthLayout.tsx' },
  { folder: 'src/routes/', purpose: 'Centralized role-aware route definitions and metadata catalog', exampleFile: 'routeConfig.ts' },
  { folder: 'src/pages/', purpose: 'Design System workbench, Workspace Home, Auth previews & route shells', exampleFile: 'DesignSystemPage.tsx' },
  { folder: 'src/services/', purpose: 'Axios HTTP client configured with VITE_API_BASE_URL and auth headers', exampleFile: 'apiClient.ts' },
  { folder: 'src/store/', purpose: 'AppContext managing theme mode, accent palette, role preview & toasts', exampleFile: 'AppContext.tsx' },
  { folder: 'src/hooks/', purpose: 'Custom hooks for store access, toast queue, and document titles', exampleFile: 'useToast.ts' },
  { folder: 'src/types/', purpose: 'Strict TypeScript contracts for UI state and PHP API responses', exampleFile: 'common.ts' },
  { folder: 'src/utils/', purpose: 'Class merger, storage helpers, and typed env config utilities', exampleFile: 'env.ts' },
];

export function ArchitecturePage() {
  useDocumentTitle(`Folder Architecture — ${envConfig.appName}`);

  return (
    <div className="space-y-5">
      <SectionHeader
        eyebrow="Project Directory"
        title="Scalable Feature Architecture"
        action={<KinetraBadge tone="brand">11 Typed Modules</KinetraBadge>}
      />

      <div className="grid gap-3.5 sm:grid-cols-2 lg:grid-cols-3">
        {ARCHITECTURE_FOLDERS.map((entry) => (
          <KinetraCard key={entry.folder} padding="md">
            <div className="flex items-center gap-2 font-mono text-sm font-bold text-brand-primary">
              <FolderTree size={15} />
              <span>{entry.folder}</span>
            </div>
            <p className="mt-1.5 text-xs leading-relaxed text-ink-gray">
              {entry.purpose}
            </p>
            <div className="mt-3 text-[11px] text-ink-muted">
              Seeded: <code className="font-mono text-ink-secondary">{entry.exampleFile}</code>
            </div>
          </KinetraCard>
        ))}
      </div>
    </div>
  );
}
