"use client";

import { formatDistanceToNow } from "date-fns";
import EmptyState from "@/components/ui/EmptyState";
import { ClockIcon } from "@heroicons/react/24/outline";

interface ActivityItem {
  id: string;
  type: string;
  description: string;
  timestamp: string;
  link?: string;
}

interface RecentActivityProps {
  activities: ActivityItem[];
}

export default function RecentActivity({ activities }: RecentActivityProps) {
  if (activities.length === 0) {
    return (
      <EmptyState
        icon={<ClockIcon className="h-12 w-12" />}
        title="No recent activity"
        description="Activity from your repositories will appear here"
      />
    );
  }

  return (
    <div className="space-y-2">
      {activities.map((activity) => (
        <div
          key={activity.id}
          className="flex items-center gap-3 px-3 py-2 rounded-md hover:bg-[var(--color-surface)]"
        >
          <div className="h-2 w-2 rounded-full bg-primary-500 shrink-0" />
          <p className="text-sm text-[var(--color-text)] flex-1">{activity.description}</p>
          <span className="text-xs text-[var(--color-text-subtle)] shrink-0">
            {formatDistanceToNow(new Date(activity.timestamp), { addSuffix: true })}
          </span>
        </div>
      ))}
    </div>
  );
}
