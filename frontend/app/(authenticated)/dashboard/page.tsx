import { requireAuth, getAccessToken } from "@/lib/session";
import { serverApi } from "@/lib/api-client";
import type { OrganizationResponse, RepositoryResponse } from "@/types/api";
import Container from "@/components/ui/Container";
import PageHeader from "@/components/ui/PageHeader";
import OrganizationCard from "@/components/dashboard/OrganizationCard";
import RepositoryList from "@/components/dashboard/RepositoryList";
import QuickActions from "@/components/dashboard/QuickActions";
import EmptyState from "@/components/ui/EmptyState";
import { BuildingOfficeIcon } from "@heroicons/react/24/outline";

export default async function DashboardPage() {
  const session = await requireAuth();
  const token = await getAccessToken();

  let organizations: OrganizationResponse[] = [];
  let repositories: RepositoryResponse[] = [];

  try {
    const [orgsRes] = await Promise.all([
      serverApi.get<OrganizationResponse[]>("/api/organizations", { token }),
    ]);
    organizations = orgsRes.data;

    // Fetch repositories from all organizations
    const repoPromises = organizations.map((org) =>
      serverApi.get<RepositoryResponse[]>(`/api/organizations/${org.id}/repositories`, { token })
        .then((res) => res.data)
        .catch(() => [] as RepositoryResponse[])
    );
    const repoResults = await Promise.all(repoPromises);
    repositories = repoResults.flat();
  } catch {
    // Will show empty state
  }

  return (
    <Container className="py-6" data-tour="dashboard">
      <PageHeader
        title={`Welcome, ${session.user?.name || "User"}`}
        description="Your organizations and repositories at a glance"
        actions={<QuickActions organizations={organizations} />}
      />

      {/* Organizations */}
      <section className="mb-8" data-tour="organizations">
        <h2 className="text-lg font-semibold mb-4">Your Organizations</h2>
        {organizations.length > 0 ? (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {organizations.map((org) => (
              <OrganizationCard
                key={org.id}
                organization={org}
                repoCount={repositories.filter((r) => r.organizationId === org.id).length}
              />
            ))}
          </div>
        ) : (
          <EmptyState
            icon={<BuildingOfficeIcon className="h-12 w-12" />}
            title="No organizations yet"
            description="Create an organization to get started with Gitty"
          />
        )}
      </section>

      {/* Repositories */}
      <section data-tour="repositories">
        <h2 className="text-lg font-semibold mb-4">Recent Repositories</h2>
        <RepositoryList repositories={repositories} />
      </section>
    </Container>
  );
}
