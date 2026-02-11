"use client";

import { CheckCircleIcon, XCircleIcon } from "@heroicons/react/24/outline";
import type { ValidationResultResponse } from "@/types/playground";

interface ValidationRunnerProps {
  result: ValidationResultResponse;
}

export default function ValidationRunner({ result }: ValidationRunnerProps) {
  const passRate = result.totalAssertions > 0
    ? Math.round((result.passed / result.totalAssertions) * 100)
    : 0;

  return (
    <div className="px-4 py-3 border-b border-[var(--color-border)] bg-[var(--color-surface)]">
      <div className="flex items-center gap-4">
        <div className="flex items-center gap-2">
          {result.failed === 0 ? (
            <CheckCircleIcon className="h-5 w-5 text-success-600" />
          ) : (
            <XCircleIcon className="h-5 w-5 text-danger-600" />
          )}
          <span className="text-sm font-semibold">
            {result.failed === 0 ? "All Passed" : `${result.failed} Failed`}
          </span>
        </div>

        <div className="flex items-center gap-3 text-xs text-[var(--color-text-muted)]">
          <span className="text-success-700">{result.passed} passed</span>
          <span className="text-danger-700">{result.failed} failed</span>
          <span>{result.totalAssertions} total</span>
        </div>

        {/* Progress bar */}
        <div className="flex-1 max-w-xs">
          <div className="h-2 bg-neutral-200 rounded-full overflow-hidden">
            <div
              className={`h-full rounded-full transition-all ${
                result.failed === 0 ? "bg-success-500" : "bg-danger-500"
              }`}
              style={{ width: `${passRate}%` }}
            />
          </div>
        </div>
        <span className="text-xs text-[var(--color-text-muted)]">{passRate}%</span>
      </div>
    </div>
  );
}
