"use client";

import { useState, useMemo } from "react";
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
import { PlusIcon, ArrowsRightLeftIcon } from "@heroicons/react/24/outline";

interface PullRequestsTabProps {
  repository: RepositoryResponse;
}

export default function PullRequestsTab({ repository }: PullRequestsTabProps) {
  const { addCheck } = useDebug();
  const fetcher = useMemo(() => createSwrFetcherWithDebug(addCheck), [addCheck]);
  const [statusFilter, setStatusFilter] = useState<PullRequestStatus | "all">("open");

  const queryParam = statusFilter === "all" ? "" : `?status=${statusFilter}`;
  const { data: pullRequests, error, isLoading } = useSWR<PullRequestResponse[]>(
    `/repositories/${repository.id}/pulls${queryParam}`,
    fetcher,
    { refreshInterval: 10000 }
  );

  const statusVariant = (status: PullRequestStatus) => {
    switch (status) {
      case "open": return "success";
      case "merged": return "info";
      case "closed": return "danger";
    }
  };

  if (isLoading) {
    return (
      <div className="flex justify-center py-8">
        <LoadingSpinner />
      </div>
    );
  }

  return (
    <div data-tour="pull-requests">
      <div className="flex items-center justify-between mb-4">
        <div className="flex items-center gap-2">
          {(["open", "merged", "closed", "all"] as const).map((status) => (
            <button
              key={status}
              onClick={() => setStatusFilter(status)}
              className={`px-3 py-1.5 text-sm rounded-md ${
                statusFilter === status
                  ? "bg-[var(--color-surface)] font-medium"
                  : "text-[var(--color-text-muted)] hover:text-[var(--color-text)]"
              }`}
            >
              {status.charAt(0).toUpperCase() + status.slice(1)}
            </button>
          ))}
        </div>
        <Link href={`/repos/${repository.organizationId}/${repository.id}/pulls/new`}>
          <Button variant="primary" size="sm">
            <PlusIcon className="h-4 w-4" />
            New Pull Request
          </Button>
        </Link>
      </div>

      {pullRequests && pullRequests.length > 0 ? (
        <div className="card divide-y divide-[var(--color-border)]">
          {pullRequests.map((pr) => (
            <Link
              key={pr.id}
              href={`/pulls/${pr.id}`}
              className="flex items-start gap-3 px-4 py-3 hover:bg-[var(--color-surface)] transition-colors"
            >
              <ArrowsRightLeftIcon className="h-4 w-4 mt-0.5 text-success-600 shrink-0" />
              <div className="flex-1 min-w-0">
                <div className="flex items-center gap-2">
                  <span className="text-sm font-medium">{pr.title}</span>
                  <Badge variant={statusVariant(pr.status)}>{pr.status}</Badge>
                </div>
                <p className="text-xs text-[var(--color-text-muted)] mt-0.5">
                  #{pr.prNumber} opened by {pr.authorUsername}{" "}
                  {formatDistanceToNow(new Date(pr.createdAt), { addSuffix: true })}
                </p>
              </div>
              <div className="text-xs text-[var(--color-text-subtle)] shrink-0">
                {pr.reviewCount > 0 && `${pr.approvalCount}/${pr.reviewCount} reviews`}
              </div>
            </Link>
          ))}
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
