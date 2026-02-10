"use client";

import { useState, useEffect } from "react";
import { useApiClient } from "@/lib/use-api-client";
import type { TeamResponse } from "@/types/api";
import Input from "@/components/ui/Input";

interface TeamSelectorProps {
  organizationId: string;
  selectedTeamIds: string[];
  onChange: (teamIds: string[]) => void;
}

export default function TeamSelector({ organizationId, selectedTeamIds, onChange }: TeamSelectorProps) {
  const api = useApiClient();
  const [teams, setTeams] = useState<TeamResponse[]>([]);
  const [search, setSearch] = useState("");

  useEffect(() => {
    api
      .get<TeamResponse[]>(`/organizations/${organizationId}/teams`)
      .then((res) => setTeams(res.data))
      .catch(() => {});
  }, [organizationId, api]);

  const filtered = teams.filter((t) =>
    t.name.toLowerCase().includes(search.toLowerCase()) && !selectedTeamIds.includes(t.id)
  );

  const selectedTeams = teams.filter((t) => selectedTeamIds.includes(t.id));

  return (
    <div className="space-y-2">
      {selectedTeams.length > 0 && (
        <div className="flex flex-wrap gap-1.5">
          {selectedTeams.map((team) => (
            <span key={team.id} className="inline-flex items-center gap-1 bg-primary-50 text-primary-700 px-2 py-1 rounded text-xs">
              {team.name}
              <button onClick={() => onChange(selectedTeamIds.filter((id) => id !== team.id))}>&times;</button>
            </span>
          ))}
        </div>
      )}

      <Input
        placeholder="Search teams..."
        value={search}
        onChange={(e) => setSearch(e.target.value)}
      />

      {search && filtered.length > 0 && (
        <div className="card max-h-32 overflow-y-auto divide-y divide-[var(--color-border)]">
          {filtered.map((team) => (
            <button
              key={team.id}
              onClick={() => onChange([...selectedTeamIds, team.id])}
              className="flex items-center w-full px-3 py-2 text-sm hover:bg-[var(--color-surface)]"
            >
              {team.name}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
