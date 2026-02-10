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
  const { data: commits, isLoading } = useSWR<CommitResponse[]>(
    `/repositories/${repositoryId}/commits`,
    fetcher
  );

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
    <div className="card divide-y divide-[var(--color-border)]">
      {commits.map((commit) => (
        <div key={commit.sha} className="flex items-center gap-3 px-4 py-3">
          <Avatar name={commit.author} size="sm" />
          <div className="flex-1 min-w-0">
            <p className="text-sm font-medium truncate">{commit.message.split("\n")[0]}</p>
            <p className="text-xs text-[var(--color-text-muted)]">
              {commit.author} committed {formatDistanceToNow(new Date(commit.date), { addSuffix: true })}
            </p>
          </div>
          <code className="text-xs text-[var(--color-text-muted)] bg-[var(--color-surface)] px-2 py-1 rounded">
            {commit.sha.slice(0, 7)}
          </code>
        </div>
      ))}
    </div>
  );
}
