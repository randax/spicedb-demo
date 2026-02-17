"use client";

import { formatDistanceToNow } from "date-fns";
import type { PullRequestResponse } from "@/types/api";
import Badge from "@/components/ui/Badge";
import Avatar from "@/components/ui/Avatar";
import {
  ArrowsRightLeftIcon,
  CheckCircleIcon,
  XCircleIcon,
} from "@heroicons/react/24/outline";

interface PRHeaderProps {
  pullRequest: PullRequestResponse;
}

export default function PRHeader({ pullRequest }: PRHeaderProps) {
  const statusMeta = () => {
    switch (pullRequest.status) {
      case "open":
        return {
          label: "Open",
          variant: "success" as const,
          icon: <CheckCircleIcon className="h-4 w-4" />,
        };
      case "merged":
        return {
          label: "Merged",
          variant: "info" as const,
          icon: <ArrowsRightLeftIcon className="h-4 w-4" />,
        };
      case "closed":
        return {
          label: "Closed",
          variant: "danger" as const,
          icon: <XCircleIcon className="h-4 w-4" />,
        };
    }
  };

  const status = statusMeta();

  return (
    <div className="mb-6 border-b border-[var(--color-border)] pb-4">
      <h1 className="text-2xl font-semibold leading-tight">
        {pullRequest.title}
        <span className="ml-2 font-normal text-[var(--color-text-muted)]">#{pullRequest.prNumber}</span>
      </h1>

      <div className="mt-3 flex flex-wrap items-center gap-2 text-sm text-[var(--color-text-muted)]">
        <Badge variant={status.variant} className="gap-1">
          {status.icon}
          {status.label}
        </Badge>
        <Avatar name={pullRequest.authorUsername} size="sm" />
        <span>
          <strong className="text-[var(--color-text)]">{pullRequest.authorUsername}</strong> opened this pull request {" "}
          {formatDistanceToNow(new Date(pullRequest.createdAt), { addSuffix: true })}
        </span>
        {pullRequest.mergedAt && pullRequest.mergedByUsername && (
          <span>
            • Merged by <strong className="text-[var(--color-text)]">{pullRequest.mergedByUsername}</strong> {" "}
            {formatDistanceToNow(new Date(pullRequest.mergedAt), { addSuffix: true })}
          </span>
        )}
      </div>

      <div className="mt-3 flex flex-wrap items-center gap-2 text-xs">
        <span className="rounded-full border border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-2.5 py-1 text-[var(--color-text-muted)]">
          {pullRequest.baseBranch}
        </span>
        <span className="text-[var(--color-text-subtle)]">←</span>
        <span className="rounded-full border border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-2.5 py-1 text-[var(--color-text-muted)]">
          {pullRequest.headBranch}
        </span>
      </div>
    </div>
  );
}
