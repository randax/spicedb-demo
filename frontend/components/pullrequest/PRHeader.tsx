"use client";

import Link from "next/link";
import { formatDistanceToNow } from "date-fns";
import type { PullRequestResponse } from "@/types/api";
import Badge from "@/components/ui/Badge";
import Avatar from "@/components/ui/Avatar";
import { ArrowsRightLeftIcon } from "@heroicons/react/24/outline";

interface PRHeaderProps {
  pullRequest: PullRequestResponse;
}

export default function PRHeader({ pullRequest }: PRHeaderProps) {
  const statusVariant = () => {
    switch (pullRequest.status) {
      case "open": return "success" as const;
      case "merged": return "info" as const;
      case "closed": return "danger" as const;
    }
  };

  return (
    <div className="mb-6">
      <div className="flex items-start gap-3">
        <ArrowsRightLeftIcon className="h-6 w-6 text-success-600 mt-1" />
        <div className="flex-1">
          <h1 className="text-xl font-bold">
            {pullRequest.title}{" "}
            <span className="text-[var(--color-text-muted)] font-normal">#{pullRequest.prNumber}</span>
          </h1>

          <div className="flex items-center gap-3 mt-2">
            <Badge variant={statusVariant()}>{pullRequest.status}</Badge>

            <div className="flex items-center gap-1.5 text-sm text-[var(--color-text-muted)]">
              <Avatar name={pullRequest.authorUsername} size="sm" />
              <span>
                <strong>{pullRequest.authorUsername}</strong> wants to merge{" "}
                <code className="text-xs">{pullRequest.headBranch}</code>
                {" into "}
                <code className="text-xs">{pullRequest.baseBranch}</code>
              </span>
            </div>
          </div>

          <p className="text-xs text-[var(--color-text-subtle)] mt-1">
            Opened {formatDistanceToNow(new Date(pullRequest.createdAt), { addSuffix: true })}
            {pullRequest.mergedAt && (
              <> &middot; Merged by {pullRequest.mergedByUsername} {formatDistanceToNow(new Date(pullRequest.mergedAt), { addSuffix: true })}</>
            )}
          </p>
        </div>
      </div>
    </div>
  );
}
