"use client";

import { useState, useMemo } from "react";
import { ExclamationTriangleIcon } from "@heroicons/react/24/outline";
import { calculateDiff, getDiffSummary } from "@/lib/diff-utils";
import { cn } from "@/lib/styles";

interface ApplyConfirmDialogProps {
  currentSchema: string;
  newSchema: string;
  isApplying: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}

export default function ApplyConfirmDialog({
  currentSchema,
  newSchema,
  isApplying,
  onConfirm,
  onCancel,
}: ApplyConfirmDialogProps) {
  const [confirmed, setConfirmed] = useState(false);

  const diffLines = useMemo(
    () => calculateDiff(currentSchema, newSchema),
    [currentSchema, newSchema]
  );

  const summary = useMemo(() => getDiffSummary(diffLines), [diffLines]);

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div className="bg-[var(--color-bg)] rounded-lg shadow-xl w-full max-w-2xl mx-4 border border-[var(--color-border)]">
        <div className="px-4 py-3 border-b border-[var(--color-border)]">
          <div className="flex items-center gap-2">
            <ExclamationTriangleIcon className="h-5 w-5 text-warning-600" />
            <h3 className="text-sm font-semibold">Confirm Apply Schema</h3>
          </div>
        </div>

        <div className="p-4 space-y-3">
          <div className="flex items-center gap-3 text-xs">
            <span className="px-2 py-0.5 rounded bg-success-100 text-success-800">
              +{summary.added} added
            </span>
            <span className="px-2 py-0.5 rounded bg-danger-100 text-danger-800">
              -{summary.removed} removed
            </span>
            <span className="px-2 py-0.5 rounded bg-warning-100 text-warning-800">
              ~{summary.changed} changed
            </span>
          </div>

          <div className="max-h-64 overflow-auto rounded border border-[var(--color-border)] bg-[var(--color-surface)] font-mono text-xs">
            {diffLines.map((line, i) => (
              <div
                key={i}
                className={cn(
                  "px-2 py-0.5",
                  line.type === "added" && "bg-success-50 text-success-800",
                  line.type === "removed" && "bg-danger-50 text-danger-800",
                  line.type === "unchanged" && "text-[var(--color-text-muted)]"
                )}
              >
                <span className="select-none mr-2 opacity-50">
                  {line.type === "added"
                    ? "+"
                    : line.type === "removed"
                    ? "-"
                    : " "}
                </span>
                {line.text || "\u00A0"}
              </div>
            ))}
          </div>

          <label className="flex items-start gap-2 text-sm cursor-pointer">
            <input
              type="checkbox"
              checked={confirmed}
              onChange={(e) => setConfirmed(e.target.checked)}
              className="mt-0.5 accent-primary-600"
            />
            <span className="text-xs">
              I understand this will modify the SpiceDB schema
            </span>
          </label>

          <div className="flex justify-end gap-2 pt-2">
            <button
              onClick={onCancel}
              className="px-3 py-1.5 text-sm rounded-md border border-[var(--color-border)] hover:bg-[var(--color-surface)]"
            >
              Cancel
            </button>
            <button
              onClick={onConfirm}
              disabled={!confirmed || isApplying}
              className="px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 disabled:opacity-50"
            >
              {isApplying ? "Applying..." : "Confirm Apply"}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
