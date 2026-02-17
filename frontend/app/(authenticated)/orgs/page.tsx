import Link from "next/link";
import { BuildingOfficeIcon } from "@heroicons/react/24/outline";
import { requireAuth, getAccessToken } from "@/lib/session";
import { serverApi } from "@/lib/api-client";
import type { OrganizationResponse, RepositoryResponse } from "@/types/api";
import Container from "@/components/ui/Container";
import PageHeader from "@/components/ui/PageHeader";
import OrganizationCard from "@/components/dashboard/OrganizationCard";
import EmptyState from "@/components/ui/EmptyState";

export default async function OrganizationsPage() {
  await requireAuth();
  const token = await getAccessToken();

  let organizations: OrganizationResponse[] = [];
  let repositoryCounts = new Map<string, number>();

  try {
    const orgsRes = await serverApi.get<OrganizationResponse[]>("/api/organizations", { token });
    organizations = orgsRes.data;

    const countEntries = await Promise.all(
      organizations.map(async (org) => {
        try {
          const reposRes = await serverApi.get<RepositoryResponse[]>(`/api/organizations/${org.id}/repositories`, { token });
          return [org.id, reposRes.data.length] as const;
        } catch {
          return [org.id, 0] as const;
        }
      })
    );

    repositoryCounts = new Map(countEntries);
  } catch {
    // Show empty state when organizations cannot be loaded
  }

  return (
    <Container className="py-6">
      <PageHeader
        title="Organizations"
        description="Browse your organizations and access their repositories."
        actions={
          <Link
            href="/orgs/new"
            className="inline-flex min-h-8 items-center rounded-md border border-[var(--btn-primary-border)] bg-[var(--btn-primary-bg)] px-3 text-sm font-medium text-[var(--btn-primary-text)] no-underline transition-colors hover:bg-[var(--btn-primary-hover-bg)]"
          >
            New Organization
          </Link>
        }
      />

      {organizations.length > 0 ? (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
          {organizations.map((org) => (
            <OrganizationCard
              key={org.id}
              organization={org}
              repoCount={repositoryCounts.get(org.id) ?? 0}
            />
          ))}
        </div>
      ) : (
        <EmptyState
          icon={<BuildingOfficeIcon className="h-12 w-12" />}
          title="No organizations yet"
          description="Create an organization to get started with Gitty."
          action={
            <Link
              href="/orgs/new"
              className="inline-flex min-h-8 items-center rounded-md border border-[var(--btn-primary-border)] bg-[var(--btn-primary-bg)] px-3 text-sm font-medium text-[var(--btn-primary-text)] no-underline transition-colors hover:bg-[var(--btn-primary-hover-bg)]"
            >
              Create Organization
            </Link>
          }
        />
      )}
    </Container>
  );
}
