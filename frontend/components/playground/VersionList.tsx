"use client";

import { format } from "date-fns";
import { ArrowPathIcon, DocumentDuplicateIcon } from "@heroicons/react/24/outline";
import type { SchemaVersionResponse } from "@/types/playground";

interface VersionListProps {
  versions: SchemaVersionResponse[];
  onCompare: (version1Id: string, version2Id: string) => void;
  onRollback: (version: SchemaVersionResponse) => void;
}

export default function VersionList({ versions, onCompare, onRollback }: VersionListProps) {
  return (
    <div className="divide-y divide-[var(--color-border)]">
      {versions.map((version, index) => (
        <div
          key={version.id}
          className={`px-4 py-3 ${version.isCurrent ? "bg-[var(--color-accent-muted)] border-l-2 border-l-[var(--color-accent)]" : ""}`}
        >
          <div className="flex items-start justify-between">
            <div>
              <div className="flex items-center gap-2 mb-1">
                <span className="font-mono text-sm font-semibold">{version.versionNumber}</span>
                {version.isCurrent && (
                  <span className="text-xs font-medium px-1.5 py-0.5 rounded border border-[var(--badge-info-border)] bg-[var(--badge-info-bg)] text-[var(--color-accent)]">
                    CURRENT
                  </span>
                )}
              </div>
              <p className="text-sm">{version.name}</p>
              {version.description && (
                <p className="text-xs text-[var(--color-text-muted)] mt-0.5">
                  {version.description}
                </p>
              )}
              <div className="flex items-center gap-2 mt-1 text-xs text-[var(--color-text-muted)]">
                {version.createdBy && <span>by {version.createdBy.displayName}</span>}
                <span>{format(new Date(version.createdAt), "MMM d, yyyy HH:mm")}</span>
              </div>
            </div>

            <div className="flex items-center gap-1">
              {index < versions.length - 1 && (
                <button
                  onClick={() => onCompare(version.id, versions[index + 1].id)}
                  className="flex items-center gap-1 px-2 py-1 text-xs rounded border border-[var(--color-border)] hover:bg-[var(--color-surface)] transition-colors"
                  title="Compare with previous version"
                >
                  <DocumentDuplicateIcon className="h-3.5 w-3.5" />
                  Diff
                </button>
              )}
              {!version.isCurrent && (
                <button
                  onClick={() => onRollback(version)}
                  className="flex items-center gap-1 px-2 py-1 text-xs rounded border border-[var(--badge-warning-border)] text-[var(--color-warning)] hover:bg-[var(--badge-warning-bg)] transition-colors"
                  title="Rollback to this version"
                >
                  <ArrowPathIcon className="h-3.5 w-3.5" />
                  Rollback
                </button>
              )}
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}
