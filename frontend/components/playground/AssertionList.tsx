"use client";

import { useState } from "react";
import {
  TrashIcon,
  CheckCircleIcon,
  XCircleIcon,
  PencilSquareIcon,
  PlayIcon,
} from "@heroicons/react/24/outline";
import type { AssertionResponse, ValidationResultResponse, AssertionResult } from "@/types/playground";

interface AssertionListProps {
  assertions: AssertionResponse[];
  validationResult: ValidationResultResponse | null;
  onDelete: (id: string) => void;
  onEdit: (assertion: AssertionResponse) => void;
  onRunSingle: (id: string) => Promise<AssertionResult>;
}

export default function AssertionList({
  assertions,
  validationResult,
  onDelete,
  onEdit,
  onRunSingle,
}: AssertionListProps) {
  const resultMap = new Map(
    validationResult?.results.map((r) => [r.assertion.id, r]) ?? []
  );

  const [runningId, setRunningId] = useState<string | null>(null);
  const [singleResults, setSingleResults] = useState<Map<string, AssertionResult>>(new Map());

  const handleRunSingle = async (id: string) => {
    setRunningId(id);
    try {
      const result = await onRunSingle(id);
      setSingleResults((prev) => {
        const next = new Map(prev);
        next.set(id, result);
        return next;
      });
      // Auto-clear the single result highlight after 5 seconds
      setTimeout(() => {
        setSingleResults((prev) => {
          const next = new Map(prev);
          next.delete(id);
          return next;
        });
      }, 5000);
    } finally {
      setRunningId(null);
    }
  };

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 gap-3 p-4">
      {assertions.map((assertion) => {
        const result = resultMap.get(assertion.id);
        const singleResult = singleResults.get(assertion.id);
        const displayResult = singleResult || result;

        return (
          <div
            key={assertion.id}
            className={`rounded-lg border p-3 transition-colors ${
              singleResult
                ? singleResult.passed
                  ? "border-success-300 bg-success-50 ring-2 ring-success-200"
                  : "border-danger-300 bg-danger-50 ring-2 ring-danger-200"
                : result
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
                {displayResult && (
                  displayResult.passed ? (
                    <CheckCircleIcon className="h-4 w-4 text-success-600" />
                  ) : (
                    <XCircleIcon className="h-4 w-4 text-danger-600" />
                  )
                )}
              </div>
              <div className="flex items-center gap-1">
                <button
                  onClick={() => handleRunSingle(assertion.id)}
                  disabled={runningId === assertion.id}
                  className="p-1 rounded text-[var(--color-text-muted)] hover:text-success-600 hover:bg-success-50"
                  title="Run this assertion"
                >
                  {runningId === assertion.id ? (
                    <span className="block h-4 w-4 animate-spin border-2 border-success-600 border-t-transparent rounded-full" />
                  ) : (
                    <PlayIcon className="h-4 w-4" />
                  )}
                </button>
                <button
                  onClick={() => onEdit(assertion)}
                  className="p-1 rounded text-[var(--color-text-muted)] hover:text-primary-600 hover:bg-primary-50"
                  title="Edit assertion"
                >
                  <PencilSquareIcon className="h-4 w-4" />
                </button>
                <button
                  onClick={() => onDelete(assertion.id)}
                  className="p-1 rounded text-[var(--color-text-muted)] hover:text-danger-600 hover:bg-danger-50"
                  title="Delete assertion"
                >
                  <TrashIcon className="h-4 w-4" />
                </button>
              </div>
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

            {displayResult && !displayResult.passed && (
              <div className="mt-2 text-xs text-danger-700">
                Expected {displayResult.expectedResult ? "ALLOWED" : "DENIED"}, got{" "}
                {displayResult.actualResult ? "ALLOWED" : "DENIED"}
              </div>
            )}

            {singleResult && singleResult.passed && (
              <div className="mt-2 text-xs text-success-700">
                Passed - {singleResult.reason}
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}
