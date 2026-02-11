"use client";

import { useState } from "react";
import { ExclamationTriangleIcon } from "@heroicons/react/24/outline";
import type { SchemaVersionResponse } from "@/types/playground";

interface RollbackConfirmDialogProps {
  version: SchemaVersionResponse;
  isRollingBack: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}

export default function RollbackConfirmDialog({
  version,
  isRollingBack,
  onConfirm,
  onCancel,
}: RollbackConfirmDialogProps) {
  const [confirmed, setConfirmed] = useState(false);

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div className="bg-[var(--color-bg)] rounded-lg shadow-xl w-full max-w-md mx-4 border border-[var(--color-border)]">
        <div className="px-4 py-3 border-b border-[var(--color-border)]">
          <div className="flex items-center gap-2">
            <ExclamationTriangleIcon className="h-5 w-5 text-warning-600" />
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
