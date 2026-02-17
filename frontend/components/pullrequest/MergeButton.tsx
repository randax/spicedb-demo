"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useApiClient } from "@/lib/use-api-client";
import type {
  PullRequestResponse,
  ReviewResponse,
  BranchProtectionResponse,
  MergeStrategy,
} from "@/types/api";
import Button from "@/components/ui/Button";
import Select from "@/components/ui/Select";
import Card from "@/components/ui/Card";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import Tooltip from "@/components/ui/Tooltip";
import toast from "react-hot-toast";

interface MergeButtonProps {
  pullRequest: PullRequestResponse;
  reviews: ReviewResponse[];
  protectionRules: BranchProtectionResponse[];
}

export default function MergeButton({ pullRequest, reviews, protectionRules }: MergeButtonProps) {
  const router = useRouter();
  const api = useApiClient();
  const [mergeStrategy, setMergeStrategy] = useState<MergeStrategy>("merge");
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [loading, setLoading] = useState(false);

  const approvalCount = reviews.filter((review) => review.status === "approved").length;
  const hasChangesRequested = reviews.some((review) => review.status === "changes_requested");

  let canMerge = true;
  let blockReason = "";

  for (const rule of protectionRules) {
    if (rule.requiredApprovals > 0 && approvalCount < rule.requiredApprovals) {
      canMerge = false;
      blockReason = `Needs ${rule.requiredApprovals - approvalCount} more approval(s)`;
      break;
    }
  }

  if (hasChangesRequested) {
    canMerge = false;
    blockReason = "Changes have been requested";
  }

  const handleMerge = async () => {
    setLoading(true);
    try {
      await api.post(`/pulls/${pullRequest.id}/merge`, { mergeStrategy });
      toast.success("Pull request merged");
      router.refresh();
    } catch {
      toast.error("Failed to merge pull request");
    } finally {
      setLoading(false);
      setConfirmOpen(false);
    }
  };

  return (
    <Card
      header={
        <div className="flex items-center justify-between gap-2">
          <span>{canMerge ? "This branch has no conflicts" : "This pull request cannot be merged yet"}</span>
          {!canMerge && <span className="text-xs text-[var(--color-danger)]">{blockReason}</span>}
        </div>
      }
    >
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
        <Select
          value={mergeStrategy}
          onChange={(e) => setMergeStrategy(e.target.value as MergeStrategy)}
          className="sm:w-48"
        >
          <option value="merge">Create merge commit</option>
          <option value="squash">Squash and merge</option>
          <option value="rebase">Rebase and merge</option>
        </Select>

        {canMerge ? (
          <Button variant="primary" onClick={() => setConfirmOpen(true)}>
            Merge pull request
          </Button>
        ) : (
          <Tooltip content={blockReason}>
            <Button variant="primary" disabled>
              Merge pull request
            </Button>
          </Tooltip>
        )}
      </div>

      <ConfirmDialog
        open={confirmOpen}
        onClose={() => setConfirmOpen(false)}
        onConfirm={handleMerge}
        title="Merge pull request"
        message={`Merge "${pullRequest.title}" into ${pullRequest.baseBranch} using ${mergeStrategy} strategy?`}
        confirmLabel="Confirm merge"
        loading={loading}
      />
    </Card>
  );
}
