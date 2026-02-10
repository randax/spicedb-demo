"use client";

import { ExclamationTriangleIcon } from "@heroicons/react/24/outline";
import Button from "@/components/ui/Button";

interface ServerErrorProps {
  message?: string;
  onRetry?: () => void;
}

export default function ServerError({ message, onRetry }: ServerErrorProps) {
  return (
    <div className="flex flex-col items-center justify-center py-16 px-4 text-center">
      <ExclamationTriangleIcon className="h-16 w-16 text-warning-500 mb-4" />
      <h2 className="text-xl font-semibold mb-2">Something Went Wrong</h2>
      <p className="text-sm text-[var(--color-text-muted)] mb-6 max-w-md">
        {message || "An unexpected error occurred. Please try again later."}
      </p>
      {onRetry && (
        <Button variant="primary" onClick={onRetry}>
          Try Again
        </Button>
      )}
    </div>
  );
}
