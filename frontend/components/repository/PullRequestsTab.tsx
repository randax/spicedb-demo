"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { formatDistanceToNow } from "date-fns";
import useSWR from "swr";
import { createSwrFetcherWithDebug } from "@/lib/api-client";
import { useDebug } from "@/lib/debug-context";
import type { RepositoryResponse, PullRequestResponse, PullRequestStatus } from "@/types/api";
import Badge from "@/components/ui/Badge";
import Button from "@/components/ui/Button";
import EmptyState from "@/components/ui/EmptyState";
import LoadingSpinner from "@/components/ui/LoadingSpinner";
import { PlusIcon, ArrowsRightLeftIcon, CheckCircleIcon, XCircleIcon } from "@heroicons/react/24/outline";

interface PullRequestsTabProps {
  repository: RepositoryResponse;
}

type StatusFilter = PullRequestStatus | "all";

export default function PullRequestsTab({ repository }: PullRequestsTabProps) {
  const { addCheck } = useDebug();
  const fetcher = useMemo(() => createSwrFetcherWithDebug(addCheck), [addCheck]);
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("open");

  const { data: allPullRequests, isLoading } = useSWR<PullRequestResponse[]>(
    `/repositories/${repository.id}/pulls`,
    fetcher,
    { refreshInterval: 10000 }
  );

  const pullRequests = useMemo(() => {
    if (!allPullRequests) {
      return [];
    }

    if (statusFilter === "all") {
      return allPullRequests;
    }

    return allPullRequests.filter((pr) => pr.status === statusFilter);
  }, [allPullRequests, statusFilter]);

  const counts = useMemo(() => {
    const rows = allPullRequests || [];
    return {
      open: rows.filter((pr) => pr.status === "open").length,
      merged: rows.filter((pr) => pr.status === "merged").length,
      closed: rows.filter((pr) => pr.status === "closed").length,
      all: rows.length,
    };
  }, [allPullRequests]);

  const statusVariant = (status: PullRequestStatus) => {
    switch (status) {
      case "open":
        return "success" as const;
      case "merged":
        return "info" as const;
      case "closed":
        return "danger" as const;
    }
  };

  const statusIcon = (status: PullRequestStatus) => {
    if (status === "open") {
      return <CheckCircleIcon className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-success)]" />;
    }
    if (status === "closed") {
      return <XCircleIcon className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-danger)]" />;
    }
    return <ArrowsRightLeftIcon className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-accent)]" />;
  };

  if (isLoading) {
    return (
      <div className="flex justify-center py-8">
        <LoadingSpinner />
      </div>
    );
  }

  return (
    <div data-tour="pull-requests" className="space-y-4">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex flex-wrap items-center gap-1 rounded-md border border-[var(--color-border)] bg-[var(--color-bg-subtle)] p-1">
          {([
            ["open", "Open"],
            ["merged", "Merged"],
            ["closed", "Closed"],
            ["all", "All"],
          ] as const).map(([status, label]) => (
            <button
              key={status}
              type="button"
              onClick={() => setStatusFilter(status)}
              className={`inline-flex items-center gap-2 rounded-md px-3 py-1.5 text-sm transition-colors ${
                statusFilter === status
                  ? "bg-[var(--color-bg)] text-[var(--color-text)] shadow-sm"
                  : "text-[var(--color-text-muted)] hover:text-[var(--color-text)]"
              }`}
            >
              <span>{label}</span>
              <Badge kind="counter">{counts[status]}</Badge>
            </button>
          ))}
        </div>

        <Link href={`/repos/${repository.organizationId}/${repository.id}/pulls/new`}>
          <Button variant="primary" size="sm">
            <PlusIcon className="h-4 w-4" />
            New pull request
          </Button>
        </Link>
      </div>

      {pullRequests.length > 0 ? (
        <div className="card overflow-hidden">
          <div className="divide-y divide-[var(--color-border)]">
            {pullRequests.map((pr) => (
              <Link
                key={pr.id}
                href={`/pulls/${pr.id}`}
                className="flex items-start gap-3 px-4 py-3 transition-colors hover:bg-[var(--color-bg-subtle)]"
              >
                {statusIcon(pr.status)}
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="truncate text-sm font-medium text-[var(--color-accent)]">{pr.title}</span>
                    <Badge variant={statusVariant(pr.status)}>{pr.status}</Badge>
                  </div>
                  <p className="mt-0.5 text-xs text-[var(--color-text-muted)]">
                    #{pr.prNumber} opened by {pr.authorUsername} {formatDistanceToNow(new Date(pr.createdAt), { addSuffix: true })}
                  </p>
                </div>
                <div className="shrink-0 text-xs text-[var(--color-text-subtle)]">
                  {pr.reviewCount > 0 ? `${pr.approvalCount}/${pr.reviewCount} reviews` : "No reviews"}
                </div>
              </Link>
            ))}
          </div>
        </div>
      ) : (
        <EmptyState
          icon={<ArrowsRightLeftIcon className="h-12 w-12" />}
          title="No pull requests"
          description={statusFilter === "all" ? "Create your first pull request" : `No ${statusFilter} pull requests`}
        />
      )}
    </div>
  );
}
