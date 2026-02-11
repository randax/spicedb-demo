"use client";

import {
  PlayIcon,
  CheckCircleIcon,
  BookmarkIcon,
  DocumentDuplicateIcon,
} from "@heroicons/react/24/outline";

interface SchemaToolbarProps {
  onApply: () => void;
  onValidate: () => void;
  onSaveVersion: () => void;
  onShowDiff: () => void;
  isApplying: boolean;
  isValidating: boolean;
  hasChanges: boolean;
  currentVersion: string;
}

export default function SchemaToolbar({
  onApply,
  onValidate,
  onSaveVersion,
  onShowDiff,
  isApplying,
  isValidating,
  hasChanges,
  currentVersion,
}: SchemaToolbarProps) {
  return (
    <div className="flex items-center justify-between px-4 py-2 border-b border-[var(--color-border)] bg-[var(--color-bg)]">
      <div className="flex items-center gap-2">
        <button
          onClick={onApply}
          disabled={isApplying || !hasChanges}
          className="flex items-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
        >
          {isApplying ? (
            <span className="animate-spin h-4 w-4 border-2 border-white border-t-transparent rounded-full" />
          ) : (
            <PlayIcon className="h-4 w-4" />
          )}
          Apply Schema
        </button>

        <button
          onClick={onValidate}
          disabled={isValidating}
          className="flex items-center gap-1.5 px-3 py-1.5 text-sm rounded-md border border-[var(--color-border)] hover:bg-[var(--color-surface)] disabled:opacity-50 transition-colors"
        >
          {isValidating ? (
            <span className="animate-spin h-4 w-4 border-2 border-current border-t-transparent rounded-full" />
          ) : (
            <CheckCircleIcon className="h-4 w-4" />
          )}
          Validate
        </button>

        <button
          onClick={onSaveVersion}
          className="flex items-center gap-1.5 px-3 py-1.5 text-sm rounded-md border border-[var(--color-border)] hover:bg-[var(--color-surface)] transition-colors"
        >
          <BookmarkIcon className="h-4 w-4" />
          Save Version
        </button>

        <button
          onClick={onShowDiff}
          disabled={!hasChanges}
          className="flex items-center gap-1.5 px-3 py-1.5 text-sm rounded-md border border-[var(--color-border)] hover:bg-[var(--color-surface)] disabled:opacity-50 transition-colors"
        >
          <DocumentDuplicateIcon className="h-4 w-4" />
          Diff
        </button>
      </div>

      <div className="flex items-center gap-2 text-xs text-[var(--color-text-muted)]">
        <span>Version: {currentVersion}</span>
        {hasChanges && (
          <span className="text-warning-600 font-medium">Unsaved changes</span>
        )}
      </div>
    </div>
  );
}
