"use client";

import { useState } from "react";
import { useApiClient } from "@/lib/use-api-client";
import type { BranchResponse } from "@/types/api";
import Badge from "@/components/ui/Badge";
import Button from "@/components/ui/Button";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import EmptyState from "@/components/ui/EmptyState";
import { TagIcon, TrashIcon, StarIcon } from "@heroicons/react/24/outline";
import toast from "react-hot-toast";

interface BranchesTabProps {
  repositoryId: string;
  branches: BranchResponse[];
}

export default function BranchesTab({ repositoryId, branches: initialBranches }: BranchesTabProps) {
  const api = useApiClient();
  const [branches, setBranches] = useState(initialBranches);
  const [deletingBranch, setDeletingBranch] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleDelete = async () => {
    if (!deletingBranch) return;
    setLoading(true);
    try {
      await api.delete(`/repositories/${repositoryId}/branches/${deletingBranch}`);
      setBranches((prev) => prev.filter((b) => b.name !== deletingBranch));
      toast.success(`Branch "${deletingBranch}" deleted`);
    } catch {
      toast.error("Failed to delete branch");
    } finally {
      setLoading(false);
      setDeletingBranch(null);
    }
  };

  if (branches.length === 0) {
    return (
      <EmptyState
        icon={<TagIcon className="h-12 w-12" />}
        title="No branches yet"
        description="Push code to create your first branch"
      />
    );
  }

  return (
    <div>
      <div className="card divide-y divide-[var(--color-border)]">
        {branches.map((branch) => (
          <div key={branch.name} className="flex items-center gap-3 px-4 py-3">
            <TagIcon className="h-4 w-4 text-[var(--color-text-muted)] shrink-0" />
            <div className="flex-1 flex items-center gap-2">
              <span className="text-sm font-medium">{branch.name}</span>
              {branch.isDefault && (
                <Badge variant="info">
                  <StarIcon className="h-3 w-3 mr-0.5" />
                  default
                </Badge>
              )}
            </div>
            <code className="text-xs text-[var(--color-text-muted)]">{branch.commitSha.slice(0, 7)}</code>
            {!branch.isDefault && (
              <button
                onClick={() => setDeletingBranch(branch.name)}
                className="p-1.5 rounded text-[var(--color-text-muted)] hover:text-danger-600 hover:bg-danger-50"
                aria-label="Delete branch"
              >
                <TrashIcon className="h-4 w-4" />
              </button>
            )}
          </div>
        ))}
      </div>

      <ConfirmDialog
        open={!!deletingBranch}
        onClose={() => setDeletingBranch(null)}
        onConfirm={handleDelete}
        title="Delete Branch"
        message={`Are you sure you want to delete branch "${deletingBranch}"?`}
        confirmLabel="Delete Branch"
        danger
        loading={loading}
      />
    </div>
  );
}
