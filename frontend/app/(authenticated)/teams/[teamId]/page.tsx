import { requireAuth, getAccessToken } from "@/lib/session";
import { serverApi } from "@/lib/api-client";
import type { TeamResponse, TeamMemberResponse } from "@/types/api";
import Container from "@/components/ui/Container";
import TeamHeader from "@/components/team/TeamHeader";
import TeamTabs from "@/components/team/TeamTabs";
import { notFound } from "next/navigation";

interface Props {
  params: Promise<{ teamId: string }>;
}

export default async function TeamPage({ params }: Props) {
  const { teamId } = await params;
  await requireAuth();
  const token = await getAccessToken();

  let team: TeamResponse;
  let members: TeamMemberResponse[] = [];
  let parentTeam: TeamResponse | null = null;

  try {
    const teamRes = await serverApi.get<TeamResponse>(`/api/teams/${teamId}`, { token });
    team = teamRes.data;

    const [membersRes] = await Promise.all([
      serverApi
        .get<TeamMemberResponse[]>(`/api/teams/${teamId}/members`, { token })
        .catch(() => ({ data: [] as TeamMemberResponse[] })),
    ]);
    members = membersRes.data;

    if (team.parentTeamId) {
      try {
        const parentRes = await serverApi.get<TeamResponse>(`/api/teams/${team.parentTeamId}`, { token });
        parentTeam = parentRes.data;
      } catch {
        // Parent team might not be accessible
      }
    }
  } catch {
    notFound();
  }

  return (
    <Container className="py-6">
      <TeamHeader team={team} parentTeam={parentTeam} memberCount={members.length} />
      <TeamTabs team={team} members={members} />
    </Container>
  );
}
