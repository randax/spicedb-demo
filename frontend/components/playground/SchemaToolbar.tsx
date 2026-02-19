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
  hasValidationErrors: boolean;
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
  hasValidationErrors,
  currentVersion,
}: SchemaToolbarProps) {
  const applyDisabled = isApplying || !hasChanges || hasValidationErrors;

  return (
    <div className="flex items-center justify-between px-4 py-2 border-b border-[var(--color-border)] bg-[var(--color-bg)]">
      <div className="flex items-center gap-2">
        <div className="relative group">
          <button
            onClick={onApply}
            disabled={applyDisabled}
            className="flex items-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
          >
            {isApplying ? (
              <span className="animate-spin h-4 w-4 border-2 border-white border-t-transparent rounded-full" />
            ) : (
              <PlayIcon className="h-4 w-4" />
            )}
            Apply Schema
          </button>
          {hasValidationErrors && (
            <div className="absolute left-0 top-full mt-1 px-2 py-1 text-xs bg-[var(--color-surface)] border border-[var(--color-border)] rounded shadow-lg whitespace-nowrap opacity-0 group-hover:opacity-100 transition-opacity z-10">
              Fix validation errors before applying
            </div>
          )}
        </div>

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
          <span className="text-[var(--color-warning)] font-medium">Unsaved changes</span>
        )}
      </div>
    </div>
  );
}
