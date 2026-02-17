"use client";

import { formatDistanceToNow } from "date-fns";
import type { ReviewResponse } from "@/types/api";
import Avatar from "@/components/ui/Avatar";
import Badge from "@/components/ui/Badge";
import Card from "@/components/ui/Card";

interface ReviewListProps {
  reviews: ReviewResponse[];
  pullRequestId: string;
}

export default function ReviewList({ reviews }: ReviewListProps) {
  if (reviews.length === 0) {
    return (
      <Card>
        <p className="text-sm text-[var(--color-text-muted)]">No reviews yet.</p>
      </Card>
    );
  }

  const statusVariant = (status: string) => {
    switch (status) {
      case "approved":
        return "success" as const;
      case "changes_requested":
        return "danger" as const;
      default:
        return "neutral" as const;
    }
  };

  const statusLabel = (status: string) => {
    switch (status) {
      case "approved":
        return "Approved";
      case "changes_requested":
        return "Changes requested";
      default:
        return "Commented";
    }
  };

  return (
    <div className="space-y-3">
      {reviews.map((review) => (
        <Card key={review.id} bodyClassName="py-0 px-0">
          <div className="border-b border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-4 py-2.5">
            <div className="flex flex-wrap items-center gap-2">
              <Avatar name={review.reviewerUsername} size="sm" />
              <span className="text-sm font-medium text-[var(--color-text)]">{review.reviewerUsername}</span>
              <Badge variant={statusVariant(review.status)}>{statusLabel(review.status)}</Badge>
              <span className="text-xs text-[var(--color-text-subtle)]">
                {formatDistanceToNow(new Date(review.createdAt), { addSuffix: true })}
              </span>
            </div>
          </div>
          <div className="px-4 py-3">
            {review.comment ? (
              <p className="whitespace-pre-wrap text-sm text-[var(--color-text)]">{review.comment}</p>
            ) : (
              <p className="text-sm text-[var(--color-text-muted)]">No comment</p>
            )}
          </div>
        </Card>
      ))}
    </div>
  );
}
