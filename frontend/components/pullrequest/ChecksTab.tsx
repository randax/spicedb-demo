"use client";

import EmptyState from "@/components/ui/EmptyState";
import { CheckCircleIcon } from "@heroicons/react/24/outline";

export default function ChecksTab() {
  return (
    <EmptyState
      icon={<CheckCircleIcon className="h-12 w-12" />}
      title="No Status Checks"
      description="Status checks will appear here when CI/CD integration is configured"
    />
  );
}
