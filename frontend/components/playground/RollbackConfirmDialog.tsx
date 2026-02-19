"use client";

import { useState, useMemo } from "react";
import { ExclamationTriangleIcon } from "@heroicons/react/24/outline";
import { calculateDiff, getDiffSummary } from "@/lib/diff-utils";
import { cn } from "@/lib/styles";
import type { SchemaVersionResponse } from "@/types/playground";

interface RollbackConfirmDialogProps {
  version: SchemaVersionResponse;
  currentSchema: string;
  isRollingBack: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}

export default function RollbackConfirmDialog({
  version,
  currentSchema,
  isRollingBack,
  onConfirm,
  onCancel,
}: RollbackConfirmDialogProps) {
  const [confirmed, setConfirmed] = useState(false);

  const diffLines = useMemo(
    () => calculateDiff(currentSchema, version.schemaContent),
    [currentSchema, version.schemaContent]
  );

  const summary = useMemo(() => getDiffSummary(diffLines), [diffLines]);

  const hasDiff = diffLines.some((l) => l.type !== "unchanged");

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div className="bg-[var(--color-bg)] rounded-lg shadow-xl w-full max-w-2xl mx-4 border border-[var(--color-border)]">
        <div className="px-4 py-3 border-b border-[var(--color-border)]">
          <div className="flex items-center gap-2">
            <ExclamationTriangleIcon className="h-5 w-5 text-[var(--color-warning)]" />
            <h3 className="text-sm font-semibold">Confirm Rollback</h3>
          </div>
        </div>

        <div className="p-4 space-y-3">
          <p className="text-sm">
            You are about to rollback to version{" "}
            <span className="font-mono font-semibold">{version.versionNumber}</span> (
            {version.name}).
          </p>

          <div className="text-xs text-[var(--color-text-muted)] space-y-1">
            <p>This will:</p>
            <ul className="list-disc list-inside space-y-0.5">
              <li>Apply the selected schema version to SpiceDB</li>
              <li>Create a new version entry (history is preserved)</li>
              <li>Not delete any existing relationships</li>
            </ul>
          </div>

          {hasDiff && (
            <>
              <div className="flex items-center gap-3 text-xs">
                <span className="px-2 py-0.5 rounded border border-[var(--badge-success-border)] bg-[var(--badge-success-bg)] text-[var(--color-success)]">
                  +{summary.added} added
                </span>
                <span className="px-2 py-0.5 rounded border border-[var(--badge-danger-border)] bg-[var(--badge-danger-bg)] text-[var(--color-danger)]">
                  -{summary.removed} removed
                </span>
                <span className="px-2 py-0.5 rounded border border-[var(--badge-warning-border)] bg-[var(--badge-warning-bg)] text-[var(--color-warning)]">
                  ~{summary.changed} changed
                </span>
              </div>

              <div className="max-h-48 overflow-auto rounded border border-[var(--color-border)] bg-[var(--color-surface)] font-mono text-xs">
                {diffLines.map((line, i) => (
                  <div
                    key={i}
                    className={cn(
                      "px-2 py-0.5",
                      line.type === "added" && "bg-[var(--badge-success-bg)] text-[var(--color-success)]",
                      line.type === "removed" && "bg-[var(--badge-danger-bg)] text-[var(--color-danger)]",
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
            </>
          )}

          {!hasDiff && (
            <p className="text-xs text-[var(--color-text-muted)] italic">
              No differences - the target version matches the current schema.
            </p>
          )}

          <label className="flex items-start gap-2 text-sm cursor-pointer">
            <input
              type="checkbox"
              checked={confirmed}
              onChange={(e) => setConfirmed(e.target.checked)}
              className="mt-0.5 accent-primary-600"
            />
            <span className="text-xs">
              I understand this will apply the selected schema to SpiceDB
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
              disabled={!confirmed || isRollingBack}
              className="px-3 py-1.5 text-sm font-medium rounded-md bg-warning-600 text-white hover:bg-warning-700 disabled:opacity-50"
            >
              {isRollingBack ? "Rolling back..." : "Confirm Rollback"}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
