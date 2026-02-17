"use client";

import type { PullRequestResponse, ReviewResponse, BranchProtectionResponse } from "@/types/api";
import Card from "@/components/ui/Card";
import ReviewForm from "./ReviewForm";
import ReviewList from "./ReviewList";
import BranchProtectionStatus from "./BranchProtectionStatus";
import MergeButton from "./MergeButton";

interface ConversationTabProps {
  pullRequest: PullRequestResponse;
  reviews: ReviewResponse[];
  protectionRules: BranchProtectionResponse[];
}

export default function ConversationTab({ pullRequest, reviews, protectionRules }: ConversationTabProps) {
  // Find applicable protection rules for the base branch
  const applicableRules = protectionRules.filter((rule) => {
    const pattern = rule.branchPattern;
    if (pattern === pullRequest.baseBranch) return true;
    if (pattern === "*") return true;
    if (pattern.endsWith("/*")) {
      const prefix = pattern.slice(0, -2);
      return pullRequest.baseBranch.startsWith(prefix + "/");
    }
    return false;
  });

  return (
    <div className="space-y-6 max-w-3xl">
      {/* PR Description */}
      {pullRequest.description && (
        <Card>
          <div className="prose prose-sm max-w-none">
            <p className="text-sm whitespace-pre-wrap">{pullRequest.description}</p>
          </div>
        </Card>
      )}

      {/* Reviews */}
      <ReviewList reviews={reviews} pullRequestId={pullRequest.id} />

      {/* Review form (only for open PRs) */}
      {pullRequest.status === "open" && (
        <ReviewForm pullRequestId={pullRequest.id} />
      )}

      {/* Branch protection status */}
      {applicableRules.length > 0 && (
        <BranchProtectionStatus
          rules={applicableRules}
          reviews={reviews}
        />
      )}

      {/* Merge button (only for open PRs) */}
      {pullRequest.status === "open" && (
        <MergeButton
          pullRequest={pullRequest}
          reviews={reviews}
          protectionRules={applicableRules}
        />
      )}
    </div>
  );
}
