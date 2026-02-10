"use client";

import { ShieldExclamationIcon } from "@heroicons/react/24/outline";
import Button from "@/components/ui/Button";
import { useRouter } from "next/navigation";

interface PermissionDeniedProps {
  action?: string;
  resource?: string;
  hint?: string;
}

export default function PermissionDenied({ action, resource, hint }: PermissionDeniedProps) {
  const router = useRouter();

  return (
    <div className="flex flex-col items-center justify-center py-16 px-4 text-center">
      <ShieldExclamationIcon className="h-16 w-16 text-danger-500 mb-4" />
      <h2 className="text-xl font-semibold mb-2">Permission Denied</h2>
      {action && (
        <p className="text-sm text-[var(--color-text-muted)] mb-2">
          You don&apos;t have permission to <strong>{action}</strong>
          {resource && <> on <strong>{resource}</strong></>}.
        </p>
      )}
      {hint && (
        <div className="mt-4 max-w-md p-4 rounded-md bg-primary-50 border border-primary-200">
          <p className="text-sm text-primary-800">
            <strong>How to get access:</strong> {hint}
          </p>
        </div>
      )}
      <div className="mt-6 flex gap-2">
        <Button variant="secondary" onClick={() => router.back()}>
          Go Back
        </Button>
        <Button variant="primary" onClick={() => router.push("/dashboard")}>
          Go to Dashboard
        </Button>
      </div>
    </div>
  );
}
