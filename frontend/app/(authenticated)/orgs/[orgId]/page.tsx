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
  params: { orgId: string };
}

export default async function OrganizationPage({ params }: Props) {
  await requireAuth();
  const token = await getAccessToken();

  let organization: OrganizationResponse;
  let members: OrganizationMemberResponse[] = [];
  let teams: TeamResponse[] = [];
  let repositories: RepositoryResponse[] = [];

  try {
    const orgRes = await serverApi.get<OrganizationResponse>(`/api/organizations/${params.orgId}`, { token });
    organization = orgRes.data;

    const [membersRes, teamsRes, reposRes] = await Promise.all([
      serverApi.get<OrganizationMemberResponse[]>(`/api/organizations/${params.orgId}/members`, { token }).catch(() => ({ data: [] as OrganizationMemberResponse[] })),
      serverApi.get<TeamResponse[]>(`/api/organizations/${params.orgId}/teams`, { token }).catch(() => ({ data: [] as TeamResponse[] })),
      serverApi.get<RepositoryResponse[]>(`/api/organizations/${params.orgId}/repositories`, { token }).catch(() => ({ data: [] as RepositoryResponse[] })),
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
