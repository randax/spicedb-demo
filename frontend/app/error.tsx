"use client";

import { useEffect } from "react";
import ServerError from "@/components/errors/ServerError";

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

  return (
    <div className="min-h-screen flex items-center justify-center">
      <ServerError
        message={error.message || "An unexpected error occurred."}
        onRetry={reset}
      />
    </div>
  );
}
