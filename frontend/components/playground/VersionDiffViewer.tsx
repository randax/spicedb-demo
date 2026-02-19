"use client";

import { XMarkIcon } from "@heroicons/react/24/outline";

interface VersionDiffViewerProps {
  diff: string[];
  onClose: () => void;
}

export default function VersionDiffViewer({ diff, onClose }: VersionDiffViewerProps) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-[1px]">
      <div className="bg-[var(--color-bg-subtle)] rounded-lg shadow-xl w-full max-w-3xl mx-4 max-h-[80vh] flex flex-col border border-[var(--color-border)]">
        <div className="flex items-center justify-between px-4 py-3 border-b border-[var(--color-border)]">
          <h3 className="text-sm font-semibold">Version Diff</h3>
          <button
            onClick={onClose}
            className="p-1 rounded hover:bg-[var(--color-surface)]"
          >
            <XMarkIcon className="h-4 w-4" />
          </button>
        </div>

        <div className="flex-1 overflow-auto p-4 font-mono text-xs bg-[var(--color-bg-inset)]">
          {diff.map((line, i) => {
            const type = line.startsWith("+") ? "added" : line.startsWith("-") ? "removed" : "unchanged";
            return (
              <div
                key={i}
                className={`px-2 py-0.5 rounded-sm ${
                  type === "added"
                    ? "bg-[var(--badge-success-bg)] text-[var(--color-success)]"
                    : type === "removed"
                    ? "bg-[var(--badge-danger-bg)] text-[var(--color-danger)]"
                    : "text-[var(--color-text-muted)]"
                }`}
              >
                <span className="select-none mr-3 inline-block w-6 text-right opacity-40">
                  {i + 1}
                </span>
                {line}
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
