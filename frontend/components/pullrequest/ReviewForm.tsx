"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useApiClient } from "@/lib/use-api-client";
import type { PRReviewStatus } from "@/types/api";
import Card from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import Textarea from "@/components/ui/Textarea";
import toast from "react-hot-toast";
import { CheckIcon, XMarkIcon, ChatBubbleLeftIcon } from "@heroicons/react/24/outline";

interface ReviewFormProps {
  pullRequestId: string;
}

export default function ReviewForm({ pullRequestId }: ReviewFormProps) {
  const router = useRouter();
  const api = useApiClient();
  const [comment, setComment] = useState("");
  const [loading, setLoading] = useState(false);

  const submitReview = async (status: PRReviewStatus) => {
    setLoading(true);
    try {
      await api.post(`/pulls/${pullRequestId}/reviews`, {
        status,
        comment: comment || undefined,
      });
      toast.success("Review submitted");
      setComment("");
      router.refresh();
    } catch {
      toast.error("Failed to submit review");
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card header={<span className="text-sm font-semibold">Submit Review</span>}>
      <div className="space-y-4">
        <Textarea
          value={comment}
          onChange={(e) => setComment(e.target.value)}
          placeholder="Leave a comment..."
          rows={4}
        />
        <div className="flex items-center gap-2 justify-end">
          <Button
            variant="secondary"
            size="sm"
            onClick={() => submitReview("commented")}
            loading={loading}
          >
            <ChatBubbleLeftIcon className="h-4 w-4" />
            Comment
          </Button>
          <Button
            variant="primary"
            size="sm"
            onClick={() => submitReview("approved")}
            loading={loading}
            className="bg-success-600 hover:bg-success-700"
          >
            <CheckIcon className="h-4 w-4" />
            Approve
          </Button>
          <Button
            variant="danger"
            size="sm"
            onClick={() => submitReview("changes_requested")}
            loading={loading}
          >
            <XMarkIcon className="h-4 w-4" />
            Request Changes
          </Button>
        </div>
      </div>
    </Card>
  );
}
