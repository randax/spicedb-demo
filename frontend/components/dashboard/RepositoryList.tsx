"use client";

import Link from "next/link";
import { formatDistanceToNow } from "date-fns";
import type { RepositoryResponse } from "@/types/api";
import Badge from "@/components/ui/Badge";
import EmptyState from "@/components/ui/EmptyState";
import { FolderIcon } from "@heroicons/react/24/outline";

interface RepositoryListProps {
  repositories: RepositoryResponse[];
}

export default function RepositoryList({ repositories }: RepositoryListProps) {
  if (repositories.length === 0) {
    return (
      <EmptyState
        icon={<FolderIcon className="h-12 w-12" />}
        title="No repositories yet"
        description="Create a repository in one of your organizations to get started"
      />
    );
  }

  const sorted = [...repositories].sort(
    (a, b) => new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime()
  );

  return (
    <div className="card divide-y divide-[var(--color-border)]">
      {sorted.map((repo) => (
        <Link
          key={repo.id}
          href={`/repos/${repo.organizationId}/${repo.id}`}
          className="flex items-center gap-4 px-4 py-3 hover:bg-[var(--color-surface)] transition-colors"
        >
          <FolderIcon className="h-4 w-4 text-[var(--color-text-muted)] shrink-0" />
          <div className="flex-1 min-w-0">
            <div className="flex items-center gap-2">
              <span className="text-xs text-[var(--color-text-muted)]">
                {repo.organizationName}
              </span>
              <span className="text-[var(--color-text-subtle)]">/</span>
              <span className="text-sm font-medium truncate">{repo.name}</span>
              <Badge variant={repo.visibility === "PUBLIC" ? "success" : "warning"}>
                {repo.visibility.toLowerCase()}
              </Badge>
            </div>
            {repo.description && (
              <p className="text-xs text-[var(--color-text-muted)] mt-0.5 truncate">
                {repo.description}
              </p>
            )}
          </div>
          <span className="text-xs text-[var(--color-text-subtle)] shrink-0">
            {formatDistanceToNow(new Date(repo.updatedAt), { addSuffix: true })}
          </span>
        </Link>
      ))}
    </div>
  );
}
