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
  const applicableRules = protectionRules.filter((rule) => {
    const pattern = rule.branchPattern;
    if (pattern === pullRequest.baseBranch || pattern === "*") {
      return true;
    }
    if (pattern.endsWith("/*")) {
      const prefix = pattern.slice(0, -2);
      return pullRequest.baseBranch.startsWith(`${prefix}/`);
    }
    return false;
  });

  return (
    <div className="space-y-4">
      {pullRequest.description && (
        <Card header={<span>Description</span>}>
          <p className="whitespace-pre-wrap text-sm text-[var(--color-text)]">{pullRequest.description}</p>
        </Card>
      )}

      <ReviewList reviews={reviews} pullRequestId={pullRequest.id} />

      {pullRequest.status === "open" && <ReviewForm pullRequestId={pullRequest.id} />}

      {applicableRules.length > 0 && <BranchProtectionStatus rules={applicableRules} reviews={reviews} />}

      {pullRequest.status === "open" && (
        <MergeButton pullRequest={pullRequest} reviews={reviews} protectionRules={applicableRules} />
      )}
    </div>
  );
}
