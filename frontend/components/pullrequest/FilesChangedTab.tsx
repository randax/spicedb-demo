"use client";

import type { PullRequestResponse } from "@/types/api";
import { DocumentDuplicateIcon } from "@heroicons/react/24/outline";

interface FilesChangedTabProps {
  pullRequest: PullRequestResponse;
}

export default function FilesChangedTab({ pullRequest }: FilesChangedTabProps) {
  return (
    <div className="card overflow-hidden">
      <div className="border-b border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-4 py-3">
        <div className="flex flex-wrap items-center gap-2 text-sm">
          <DocumentDuplicateIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
          <span className="font-medium text-[var(--color-text)]">Files changed</span>
          <span className="text-[var(--color-text-muted)]">{pullRequest.baseBranch}</span>
          <span className="text-[var(--color-text-subtle)]">←</span>
          <span className="text-[var(--color-text-muted)]">{pullRequest.headBranch}</span>
        </div>
      </div>
      <div className="px-4 py-10 text-center">
        <p className="text-sm font-medium text-[var(--color-text)]">Diff view not available yet</p>
        <p className="mt-1 text-sm text-[var(--color-text-muted)]">
          Full file diffs will appear here when the diff API endpoint is implemented.
        </p>
      </div>
    </div>
  );
}
