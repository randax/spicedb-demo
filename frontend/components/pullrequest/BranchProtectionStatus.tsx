"use client";

import type { BranchProtectionResponse, ReviewResponse } from "@/types/api";
import Card from "@/components/ui/Card";
import { CheckCircleIcon, XCircleIcon, ShieldCheckIcon } from "@heroicons/react/24/outline";

interface BranchProtectionStatusProps {
  rules: BranchProtectionResponse[];
  reviews: ReviewResponse[];
}

interface CheckItem {
  label: string;
  satisfied: boolean;
  description: string;
}

export default function BranchProtectionStatus({ rules, reviews }: BranchProtectionStatusProps) {
  const approvalCount = reviews.filter((r) => r.status === "approved").length;
  const hasChangesRequested = reviews.some((r) => r.status === "changes_requested");

  const checks: CheckItem[] = [];

  for (const rule of rules) {
    if (rule.requirePullRequest) {
      checks.push({
        label: "Pull request required",
        satisfied: true, // We are already in a PR
        description: "Changes must be made through a pull request",
      });
    }

    if (rule.requiredApprovals > 0) {
      checks.push({
        label: `${rule.requiredApprovals} approval(s) required`,
        satisfied: approvalCount >= rule.requiredApprovals,
        description: `${approvalCount} of ${rule.requiredApprovals} required approvals`,
      });
    }

    if (rule.requireCodeOwnerApproval) {
      checks.push({
        label: "Code owner approval required",
        satisfied: false, // Would need code owner data to determine
        description: "A code owner must approve changes",
      });
    }

    if (rule.requireStatusChecks) {
      checks.push({
        label: "Status checks must pass",
        satisfied: false, // Placeholder for CI integration
        description: "All required status checks must pass",
      });
    }

    if (hasChangesRequested) {
      checks.push({
        label: "No changes requested",
        satisfied: false,
        description: "A reviewer has requested changes that must be addressed",
      });
    }

    for (const team of rule.requiredReviewerTeams) {
      checks.push({
        label: `${team.requiredApprovals} approval(s) from ${team.teamName}`,
        satisfied: false, // Would need team membership data
        description: `Requires ${team.requiredApprovals} approval(s) from team "${team.teamName}"`,
      });
    }
  }

  if (checks.length === 0) return null;

  const allSatisfied = checks.every((c) => c.satisfied);

  return (
    <Card
      header={
        <div className="flex items-center gap-2">
          <ShieldCheckIcon className={`h-4 w-4 ${allSatisfied ? "text-[var(--color-success)]" : "text-[var(--color-warning)]"}`} />
          <span className="text-sm font-semibold">
            {allSatisfied ? "All checks passed" : "Some checks are pending"}
          </span>
        </div>
      }
    >
      <div className="space-y-2">
        {checks.map((check, index) => (
          <div key={index} className="flex items-start gap-2 rounded-md border border-[var(--color-border-muted)] bg-[var(--color-bg-subtle)] px-3 py-2">
            {check.satisfied ? (
              <CheckCircleIcon className="mt-0.5 h-5 w-5 shrink-0 text-[var(--color-success)]" />
            ) : (
              <XCircleIcon className="mt-0.5 h-5 w-5 shrink-0 text-[var(--color-danger)]" />
            )}
            <div>
              <p className="text-sm font-medium">{check.label}</p>
              <p className="text-xs text-[var(--color-text-muted)]">{check.description}</p>
            </div>
          </div>
        ))}
      </div>
    </Card>
  );
}
