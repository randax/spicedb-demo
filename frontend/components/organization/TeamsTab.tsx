"use client";

import Link from "next/link";
import type { TeamResponse } from "@/types/api";
import Button from "@/components/ui/Button";
import Badge from "@/components/ui/Badge";
import EmptyState from "@/components/ui/EmptyState";
import { PlusIcon, UserGroupIcon } from "@heroicons/react/24/outline";

interface TeamsTabProps {
  teams: TeamResponse[];
  organizationId: string;
}

export default function TeamsTab({ teams, organizationId }: TeamsTabProps) {
  // Build parent-child relationships
  const rootTeams = teams.filter((t) => !t.parentTeamId);
  const childTeamsMap = new Map<string, TeamResponse[]>();

  teams.forEach((team) => {
    if (team.parentTeamId) {
      const children = childTeamsMap.get(team.parentTeamId) || [];
      children.push(team);
      childTeamsMap.set(team.parentTeamId, children);
    }
  });

  function renderTeam(team: TeamResponse, depth: number = 0) {
    const children = childTeamsMap.get(team.id) || [];
    return (
      <div key={team.id}>
        <Link
          href={`/teams/${team.id}`}
          className="flex items-center gap-3 px-4 py-3 hover:bg-[var(--color-surface)] transition-colors"
          style={{ paddingLeft: `${16 + depth * 24}px` }}
        >
          <UserGroupIcon className="h-4 w-4 text-[var(--color-text-muted)] shrink-0" />
          <div className="flex-1 min-w-0">
            <div className="flex items-center gap-2">
              <span className="text-sm font-medium">{team.name}</span>
              <Badge variant={team.privacy === "visible" ? "neutral" : "warning"}>
                {team.privacy}
              </Badge>
            </div>
            {team.description && (
              <p className="text-xs text-[var(--color-text-muted)] truncate">{team.description}</p>
            )}
          </div>
        </Link>
        {children.map((child) => renderTeam(child, depth + 1))}
      </div>
    );
  }

  return (
    <div data-tour="teams">
      <div className="flex justify-end mb-4">
        <Link href={`/orgs/${organizationId}/teams/new`}>
          <Button variant="primary" size="sm">
            <PlusIcon className="h-4 w-4" />
            New Team
          </Button>
        </Link>
      </div>

      {rootTeams.length > 0 ? (
        <div className="card divide-y divide-[var(--color-border)]">
          {rootTeams.map((team) => renderTeam(team))}
        </div>
      ) : (
        <EmptyState
          icon={<UserGroupIcon className="h-12 w-12" />}
          title="No teams yet"
          description="Create a team to organize members and manage repository access"
        />
      )}
    </div>
  );
}
