"use client";

import { useState, useEffect } from "react";
import { useApiClient } from "@/lib/use-api-client";
import type { RepositoryAccessResponse } from "@/types/api";
import Section from "@/components/ui/Section";
import Card from "@/components/ui/Card";
import Badge from "@/components/ui/Badge";
import Button from "@/components/ui/Button";
import LoadingSpinner from "@/components/ui/LoadingSpinner";
import { TrashIcon, UserGroupIcon, UserIcon } from "@heroicons/react/24/outline";
import toast from "react-hot-toast";

interface AccessManagementProps {
  repositoryId: string;
}

export default function AccessManagement({ repositoryId }: AccessManagementProps) {
  const api = useApiClient();
  const [accesses, setAccesses] = useState<RepositoryAccessResponse[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .get<RepositoryAccessResponse[]>(`/repositories/${repositoryId}/access`)
      .then((res) => setAccesses(res.data))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [repositoryId, api]);

  const handleRemoveAccess = async (access: RepositoryAccessResponse) => {
    const endpoint = access.type === "TEAM"
      ? `/repositories/${repositoryId}/access/teams/${access.id}`
      : `/repositories/${repositoryId}/access/users/${access.id}`;

    try {
      await api.delete(endpoint);
      setAccesses((prev) => prev.filter((a) => !(a.id === access.id && a.type === access.type)));
      toast.success("Access removed");
    } catch {
      toast.error("Failed to remove access");
    }
  };

  const accessVariant = (level: string) => {
    switch (level.toUpperCase()) {
      case "ADMIN": return "danger" as const;
      case "WRITE": return "warning" as const;
      case "READ": return "info" as const;
      default: return "neutral" as const;
    }
  };

  return (
    <Section title="Access Management" description="Manage who can access this repository">
      <Card>
        {loading ? (
          <div className="flex justify-center py-4">
            <LoadingSpinner />
          </div>
        ) : accesses.length > 0 ? (
          <div className="divide-y divide-[var(--color-border)] -mx-4 -my-4">
            {accesses.map((access) => (
              <div key={`${access.type}-${access.id}`} className="flex items-center gap-3 px-4 py-3">
                {access.type === "TEAM" ? (
                  <UserGroupIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
                ) : (
                  <UserIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
                )}
                <div className="flex-1">
                  <span className="text-sm font-medium">{access.name}</span>
                  <span className="text-xs text-[var(--color-text-muted)] ml-2">{access.type.toLowerCase()}</span>
                </div>
                <Badge variant={accessVariant(access.accessLevel)}>
                  {access.accessLevel.toLowerCase()}
                </Badge>
                <button
                  onClick={() => handleRemoveAccess(access)}
                  className="p-1 rounded text-[var(--color-text-muted)] hover:text-danger-600"
                  aria-label="Remove access"
                >
                  <TrashIcon className="h-4 w-4" />
                </button>
              </div>
            ))}
          </div>
        ) : (
          <p className="text-sm text-[var(--color-text-muted)] text-center py-4">
            No explicit access grants. Access may be inherited from the organization.
          </p>
        )}
      </Card>
    </Section>
  );
}
