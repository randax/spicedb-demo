"use client";

import { formatDistanceToNow } from "date-fns";
import type { ReviewResponse } from "@/types/api";
import Avatar from "@/components/ui/Avatar";
import Badge from "@/components/ui/Badge";

interface ReviewListProps {
  reviews: ReviewResponse[];
  pullRequestId: string;
}

export default function ReviewList({ reviews }: ReviewListProps) {
  if (reviews.length === 0) return null;

  const statusVariant = (status: string) => {
    switch (status) {
      case "approved": return "success" as const;
      case "changes_requested": return "danger" as const;
      default: return "neutral" as const;
    }
  };

  const statusLabel = (status: string) => {
    switch (status) {
      case "approved": return "Approved";
      case "changes_requested": return "Changes Requested";
      default: return "Commented";
    }
  };

  return (
    <div className="space-y-3">
      {reviews.map((review) => (
        <div key={review.id} className="card px-4 py-3">
          <div className="flex items-center gap-2 mb-2">
            <Avatar name={review.reviewerUsername} size="sm" />
            <span className="text-sm font-medium">{review.reviewerUsername}</span>
            <Badge variant={statusVariant(review.status)}>{statusLabel(review.status)}</Badge>
            <span className="text-xs text-[var(--color-text-subtle)]">
              {formatDistanceToNow(new Date(review.createdAt), { addSuffix: true })}
            </span>
          </div>
          {review.comment && (
            <p className="text-sm text-[var(--color-text-muted)] ml-10 whitespace-pre-wrap">
              {review.comment}
            </p>
          )}
        </div>
      ))}
    </div>
  );
}
