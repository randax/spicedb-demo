import { requireAuth, getAccessToken } from "@/lib/session";
import { serverApi } from "@/lib/api-client";
import type {
  OrganizationResponse,
  OrganizationMemberResponse,
  TeamResponse,
  RepositoryResponse,
} from "@/types/api";
import Container from "@/components/ui/Container";
import OrganizationHeader from "@/components/organization/OrganizationHeader";
import OrganizationTabs from "@/components/organization/OrganizationTabs";
import { notFound } from "next/navigation";

interface Props {
  params: Promise<{ orgId: string }>;
}

export default async function OrganizationPage({ params }: Props) {
  const { orgId } = await params;
  await requireAuth();
  const token = await getAccessToken();

  let organization: OrganizationResponse;
  let members: OrganizationMemberResponse[] = [];
  let teams: TeamResponse[] = [];
  let repositories: RepositoryResponse[] = [];

  try {
    const orgRes = await serverApi.get<OrganizationResponse>(`/api/organizations/${orgId}`, { token });
    organization = orgRes.data;

    const [membersRes, teamsRes, reposRes] = await Promise.all([
      serverApi
        .get<OrganizationMemberResponse[]>(`/api/organizations/${orgId}/members`, { token })
        .catch(() => ({ data: [] as OrganizationMemberResponse[] })),
      serverApi
        .get<TeamResponse[]>(`/api/organizations/${orgId}/teams`, { token })
        .catch(() => ({ data: [] as TeamResponse[] })),
      serverApi
        .get<RepositoryResponse[]>(`/api/organizations/${orgId}/repositories`, { token })
        .catch(() => ({ data: [] as RepositoryResponse[] })),
    ]);

    members = membersRes.data;
    teams = teamsRes.data;
    repositories = reposRes.data;
  } catch {
    notFound();
  }

  return (
    <Container className="py-6">
      <OrganizationHeader organization={organization} memberCount={members.length} />
      <OrganizationTabs
        organization={organization}
        members={members}
        teams={teams}
        repositories={repositories}
      />
    </Container>
  );
}
