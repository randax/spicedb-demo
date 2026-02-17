"use client";

import Link from "next/link";
import { UserGroupIcon, ChevronRightIcon } from "@heroicons/react/24/outline";
import type { TeamResponse } from "@/types/api";
import Badge from "@/components/ui/Badge";

interface TeamHeaderProps {
  team: TeamResponse;
  parentTeam: TeamResponse | null;
  memberCount: number;
}

export default function TeamHeader({ team, parentTeam, memberCount }: TeamHeaderProps) {
  return (
    <div className="mb-6">
      {/* Breadcrumb */}
      {parentTeam && (
        <div className="flex items-center gap-1 text-sm text-[var(--color-text-muted)] mb-2">
          <Link href={`/teams/${parentTeam.id}`} className="hover:text-primary-600">
            {parentTeam.name}
          </Link>
          <ChevronRightIcon className="h-3 w-3" />
          <span className="text-[var(--color-text)]">{team.name}</span>
        </div>
      )}

      <div className="flex items-start gap-4">
        <div className="p-3 rounded-lg bg-[var(--color-surface)]">
          <UserGroupIcon className="h-8 w-8 text-[var(--color-text-muted)]" />
        </div>
        <div className="flex-1">
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-bold">{team.name}</h1>
            <Badge variant={team.privacy === "visible" ? "neutral" : "warning"}>
              {team.privacy}
            </Badge>
          </div>
          {team.description && (
            <p className="text-sm text-[var(--color-text-muted)] mt-1">{team.description}</p>
          )}
          <div className="flex items-center gap-4 mt-2 text-xs text-[var(--color-text-subtle)]">
            <span>{memberCount} members</span>
          </div>
        </div>
      </div>
    </div>
  );
}
