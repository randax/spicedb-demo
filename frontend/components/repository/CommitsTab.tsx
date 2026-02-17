"use client";

import { formatDistanceToNow } from "date-fns";
import { useMemo } from "react";
import useSWR from "swr";
import { createSwrFetcherWithDebug } from "@/lib/api-client";
import { useDebug } from "@/lib/debug-context";
import type { CommitResponse } from "@/types/api";
import Avatar from "@/components/ui/Avatar";
import LoadingSpinner from "@/components/ui/LoadingSpinner";
import EmptyState from "@/components/ui/EmptyState";
import { ClockIcon } from "@heroicons/react/24/outline";

interface CommitsTabProps {
  repositoryId: string;
}

export default function CommitsTab({ repositoryId }: CommitsTabProps) {
  const { addCheck } = useDebug();
  const fetcher = useMemo(() => createSwrFetcherWithDebug(addCheck), [addCheck]);
  const { data: commits, isLoading } = useSWR<CommitResponse[]>(`/repositories/${repositoryId}/commits`, fetcher);

  if (isLoading) {
    return (
      <div className="flex justify-center py-8">
        <LoadingSpinner />
      </div>
    );
  }

  if (!commits || commits.length === 0) {
    return (
      <EmptyState
        icon={<ClockIcon className="h-12 w-12" />}
        title="No commits yet"
        description="Push some commits to see the history"
      />
    );
  }

  return (
    <div className="card overflow-hidden">
      <div className="border-b border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-4 py-2.5 text-xs text-[var(--color-text-muted)]">
        {commits.length} commit{commits.length === 1 ? "" : "s"}
      </div>
      <div className="divide-y divide-[var(--color-border)]">
        {commits.map((commit) => (
          <div key={commit.sha} className="flex items-start gap-3 px-4 py-3">
            <Avatar name={commit.author} size="sm" className="mt-0.5" />
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-medium text-[var(--color-accent)]">{commit.message.split("\n")[0]}</p>
              <p className="mt-0.5 text-xs text-[var(--color-text-muted)]">
                {commit.author} committed {formatDistanceToNow(new Date(commit.date), { addSuffix: true })}
              </p>
            </div>
            <code className="rounded-md border border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-2 py-0.5 text-xs text-[var(--color-text-muted)]">
              {commit.sha.slice(0, 7)}
            </code>
          </div>
        ))}
      </div>
    </div>
  );
}
