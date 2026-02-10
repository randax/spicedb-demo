"use client";

import { useState } from "react";
import { ShieldExclamationIcon } from "@heroicons/react/24/outline";
import Button from "@/components/ui/Button";
import { useRouter } from "next/navigation";
import type { DebugInfo } from "@/types/api";
import RelationshipGraphModal from "@/components/debug/RelationshipGraphModal";

interface PermissionDeniedProps {
  action?: string;
  resource?: string;
  hint?: string;
  debugInfo?: DebugInfo;
  resourceType?: string;
  resourceId?: string;
}

export default function PermissionDenied({
  action,
  resource,
  hint,
  debugInfo,
  resourceType,
  resourceId,
}: PermissionDeniedProps) {
  const router = useRouter();
  const [graphOpen, setGraphOpen] = useState(false);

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
      {debugInfo && (
        <div className="mt-4 max-w-md w-full text-left">
          <div className="p-4 rounded-md bg-neutral-50 border border-[var(--color-border)]">
            <h3 className="text-xs font-semibold uppercase text-[var(--color-text-muted)] mb-2">
              SpiceDB Permission Check
            </h3>
            <dl className="space-y-1.5 text-sm">
              {debugInfo.check && (
                <div>
                  <dt className="text-xs text-[var(--color-text-muted)]">Check</dt>
                  <dd className="font-mono text-xs break-all">{debugInfo.check}</dd>
                </div>
              )}
              {debugInfo.result && (
                <div>
                  <dt className="text-xs text-[var(--color-text-muted)]">Result</dt>
                  <dd className={`font-medium ${debugInfo.result === "allowed" ? "text-success-600" : "text-danger-600"}`}>
                    {debugInfo.result}
                  </dd>
                </div>
              )}
              {debugInfo.reason && (
                <div>
                  <dt className="text-xs text-[var(--color-text-muted)]">Reason</dt>
                  <dd className="text-xs">{debugInfo.reason}</dd>
                </div>
              )}
              {debugInfo.durationMs && (
                <div>
                  <dt className="text-xs text-[var(--color-text-muted)]">Duration</dt>
                  <dd className="text-xs">{debugInfo.durationMs}ms</dd>
                </div>
              )}
            </dl>
          </div>
        </div>
      )}
      <div className="mt-6 flex gap-2">
        <Button variant="secondary" onClick={() => router.back()}>
          Go Back
        </Button>
        {resourceType && resourceId && (
          <Button variant="secondary" onClick={() => setGraphOpen(true)}>
            View Relationship Graph
          </Button>
        )}
        <Button variant="primary" onClick={() => router.push("/dashboard")}>
          Go to Dashboard
        </Button>
      </div>

      {resourceType && resourceId && (
        <RelationshipGraphModal
          open={graphOpen}
          onClose={() => setGraphOpen(false)}
          resourceType={resourceType}
          resourceId={resourceId}
          resourceName={resource || `${resourceType}/${resourceId}`}
        />
      )}
    </div>
  );
}
