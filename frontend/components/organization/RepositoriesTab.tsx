"use client";

import { useState } from "react";
import Link from "next/link";
import { formatDistanceToNow } from "date-fns";
import type { RepositoryResponse } from "@/types/api";
import Badge from "@/components/ui/Badge";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import EmptyState from "@/components/ui/EmptyState";
import { PlusIcon, FolderIcon, MagnifyingGlassIcon } from "@heroicons/react/24/outline";

interface RepositoriesTabProps {
  repositories: RepositoryResponse[];
  organizationId: string;
}

export default function RepositoriesTab({ repositories, organizationId }: RepositoriesTabProps) {
  const [search, setSearch] = useState("");
  const [visibilityFilter, setVisibilityFilter] = useState<"all" | "PUBLIC" | "PRIVATE">("all");

  const filtered = repositories.filter((repo) => {
    const matchesSearch = repo.name.toLowerCase().includes(search.toLowerCase());
    const matchesVisibility = visibilityFilter === "all" || repo.visibility === visibilityFilter;
    return matchesSearch && matchesVisibility;
  });

  return (
    <div>
      <div className="flex items-center gap-3 mb-4">
        <div className="relative flex-1">
          <MagnifyingGlassIcon className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-[var(--color-text-subtle)]" />
          <Input
            placeholder="Find a repository..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="pl-9"
          />
        </div>
        <select
          value={visibilityFilter}
          onChange={(e) => setVisibilityFilter(e.target.value as typeof visibilityFilter)}
          className="input-field w-auto"
        >
          <option value="all">All</option>
          <option value="PUBLIC">Public</option>
          <option value="PRIVATE">Private</option>
        </select>
        <Link href={`/orgs/${organizationId}/repos/new`}>
          <Button variant="primary" size="sm">
            <PlusIcon className="h-4 w-4" />
            New
          </Button>
        </Link>
      </div>

      {filtered.length > 0 ? (
        <div className="card divide-y divide-[var(--color-border)]">
          {filtered.map((repo) => (
            <Link
              key={repo.id}
              href={`/repos/${repo.organizationId}/${repo.id}`}
              className="flex items-center gap-3 px-4 py-3 hover:bg-[var(--color-surface)] transition-colors"
            >
              <FolderIcon className="h-4 w-4 text-[var(--color-text-muted)] shrink-0" />
              <div className="flex-1 min-w-0">
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-primary-600 hover:underline">{repo.name}</span>
                  <Badge variant={repo.visibility === "PUBLIC" ? "success" : "warning"}>
                    {repo.visibility.toLowerCase()}
                  </Badge>
                </div>
                {repo.description && (
                  <p className="text-xs text-[var(--color-text-muted)] mt-0.5 truncate">{repo.description}</p>
                )}
              </div>
              <span className="text-xs text-[var(--color-text-subtle)]">
                {formatDistanceToNow(new Date(repo.updatedAt), { addSuffix: true })}
              </span>
            </Link>
          ))}
        </div>
      ) : (
        <EmptyState
          icon={<FolderIcon className="h-12 w-12" />}
          title="No repositories found"
          description={search ? "Try a different search term" : "Create your first repository"}
        />
      )}
    </div>
  );
}
