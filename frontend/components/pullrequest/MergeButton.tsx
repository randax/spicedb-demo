"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useApiClient } from "@/lib/use-api-client";
import type { PullRequestResponse, ReviewResponse, BranchProtectionResponse, MergeStrategy } from "@/types/api";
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

  // Check merge eligibility
  const approvalCount = reviews.filter((r) => r.status === "approved").length;
  const hasChangesRequested = reviews.some((r) => r.status === "changes_requested");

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
      toast.success("Pull request merged!");
      router.refresh();
    } catch {
      toast.error("Failed to merge pull request");
    } finally {
      setLoading(false);
      setConfirmOpen(false);
    }
  };

  return (
    <Card>
      <div className="flex items-center gap-3">
        <Select
          value={mergeStrategy}
          onChange={(e) => setMergeStrategy(e.target.value as MergeStrategy)}
          className="w-40"
        >
          <option value="merge">Merge commit</option>
          <option value="squash">Squash and merge</option>
          <option value="rebase">Rebase and merge</option>
        </Select>

        {canMerge ? (
          <Button
            variant="primary"
            onClick={() => setConfirmOpen(true)}
            className="bg-success-600 hover:bg-success-700"
          >
            Merge Pull Request
          </Button>
        ) : (
          <Tooltip content={blockReason}>
            <Button variant="primary" disabled>
              Merge Pull Request
            </Button>
          </Tooltip>
        )}

        {!canMerge && (
          <span className="text-xs text-danger-600">{blockReason}</span>
        )}
      </div>

      <ConfirmDialog
        open={confirmOpen}
        onClose={() => setConfirmOpen(false)}
        onConfirm={handleMerge}
        title="Merge Pull Request"
        message={`Merge "${pullRequest.title}" into ${pullRequest.baseBranch} using ${mergeStrategy} strategy?`}
        confirmLabel="Confirm Merge"
        loading={loading}
      />
    </Card>
  );
}
