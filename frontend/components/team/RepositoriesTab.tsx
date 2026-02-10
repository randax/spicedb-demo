"use client";

import EmptyState from "@/components/ui/EmptyState";
import { FolderIcon } from "@heroicons/react/24/outline";

interface RepositoriesTabProps {
  teamId: string;
}

export default function RepositoriesTab({ teamId }: RepositoriesTabProps) {
  // Team repositories are managed through repository access settings
  // This tab shows which repositories the team has access to
  return (
    <EmptyState
      icon={<FolderIcon className="h-12 w-12" />}
      title="Repository Access"
      description="Repository access is managed from each repository's settings page. Navigate to a repository and grant this team access from the Settings > Access tab."
    />
  );
}
