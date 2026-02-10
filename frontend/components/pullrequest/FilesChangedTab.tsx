"use client";

import type { PullRequestResponse } from "@/types/api";
import EmptyState from "@/components/ui/EmptyState";
import { DocumentDuplicateIcon } from "@heroicons/react/24/outline";

interface FilesChangedTabProps {
  pullRequest: PullRequestResponse;
}

export default function FilesChangedTab({ pullRequest }: FilesChangedTabProps) {
  return (
    <EmptyState
      icon={<DocumentDuplicateIcon className="h-12 w-12" />}
      title="File Diff View"
      description={`Comparing changes from ${pullRequest.headBranch} to ${pullRequest.baseBranch}. Full diff view will be available when the diff API endpoint is implemented.`}
    />
  );
}
