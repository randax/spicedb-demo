"use client";

import { TrashIcon, CheckCircleIcon, XCircleIcon } from "@heroicons/react/24/outline";
import type { AssertionResponse, ValidationResultResponse } from "@/types/playground";

interface AssertionListProps {
  assertions: AssertionResponse[];
  validationResult: ValidationResultResponse | null;
  onDelete: (id: string) => void;
}

export default function AssertionList({
  assertions,
  validationResult,
  onDelete,
}: AssertionListProps) {
  const resultMap = new Map(
    validationResult?.results.map((r) => [r.assertion.id, r]) ?? []
  );

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 gap-3 p-4">
      {assertions.map((assertion) => {
        const result = resultMap.get(assertion.id);

        return (
          <div
            key={assertion.id}
            className={`rounded-lg border p-3 ${
              result
                ? result.passed
                  ? "border-success-300 bg-success-50"
                  : "border-danger-300 bg-danger-50"
                : "border-[var(--color-border)]"
            }`}
          >
            <div className="flex items-start justify-between mb-2">
              <div className="flex items-center gap-2">
                <span
                  className={`text-xs font-medium px-1.5 py-0.5 rounded ${
                    assertion.assertionType === "assertTrue"
                      ? "bg-success-100 text-success-800"
                      : "bg-danger-100 text-danger-800"
                  }`}
                >
                  {assertion.assertionType}
                </span>
                {result && (
                  result.passed ? (
                    <CheckCircleIcon className="h-4 w-4 text-success-600" />
                  ) : (
                    <XCircleIcon className="h-4 w-4 text-danger-600" />
                  )
                )}
              </div>
              <button
                onClick={() => onDelete(assertion.id)}
                className="p-1 rounded text-[var(--color-text-muted)] hover:text-danger-600 hover:bg-danger-50"
              >
                <TrashIcon className="h-4 w-4" />
              </button>
            </div>

            <div className="text-xs font-mono space-y-0.5">
              <p>
                <span className="text-[var(--color-text-muted)]">subject:</span>{" "}
                {assertion.subject}
              </p>
              <p>
                <span className="text-[var(--color-text-muted)]">permission:</span>{" "}
                {assertion.permission}
              </p>
              <p>
                <span className="text-[var(--color-text-muted)]">resource:</span>{" "}
                {assertion.resource}
              </p>
            </div>

            {assertion.description && (
              <p className="text-xs text-[var(--color-text-muted)] mt-2 italic">
                {assertion.description}
              </p>
            )}

            {result && !result.passed && (
              <div className="mt-2 text-xs text-danger-700">
                Expected {result.expectedResult ? "ALLOWED" : "DENIED"}, got{" "}
                {result.actualResult ? "ALLOWED" : "DENIED"}
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}
