"use client";

import { useEffect } from "react";
import ServerError from "@/components/errors/ServerError";
import PermissionDenied from "@/components/errors/PermissionDenied";
import { ApiError } from "@/lib/api-client";

function parseCheckString(check: string) {
  // Format: "user:{userId} can {permission} {resourceType}:{resourceId}"
  const match = check.match(/^user:\S+\s+can\s+(\S+)\s+(\S+):(\S+)$/);
  if (match) {
    return { permission: match[1], resourceType: match[2], resourceId: match[3] };
  }
  return null;
}

export default function Error({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  useEffect(() => {
    console.error("Application error:", error);
  }, [error]);

  if (error instanceof ApiError && error.status === 403) {
    const debugInfo = error.debugInfo;
    const body = error.body || {};
    const hint = (body.hint as string) || undefined;

    let action: string | undefined;
    let resourceType: string | undefined;
    let resourceId: string | undefined;

    if (debugInfo?.check) {
      const parsed = parseCheckString(debugInfo.check);
      if (parsed) {
        action = parsed.permission;
        resourceType = parsed.resourceType;
        resourceId = parsed.resourceId;
      }
    }

    return (
      <div className="min-h-screen flex items-center justify-center">
        <PermissionDenied
          action={action}
          resource={resourceType && resourceId ? `${resourceType}/${resourceId}` : undefined}
          hint={hint}
          debugInfo={debugInfo}
          resourceType={resourceType}
          resourceId={resourceId}
        />
      </div>
    );
  }

  return (
    <div className="min-h-screen flex items-center justify-center">
      <ServerError
        message={error.message || "An unexpected error occurred."}
        onRetry={reset}
      />
    </div>
  );
}
