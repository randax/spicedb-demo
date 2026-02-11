"use client";

import Link from "next/link";
import { XMarkIcon, TrashIcon, PencilIcon } from "@heroicons/react/24/outline";
import { useDebug } from "@/lib/debug-context";
import { cn } from "@/lib/styles";
import Badge from "@/components/ui/Badge";

export default function DebugPanel() {
  const { panelOpen, setPanelOpen, checks, clearChecks, enabled, toggleDebug } = useDebug();

  if (!panelOpen) return null;

  return (
    <div className="fixed top-14 right-0 bottom-0 w-80 lg:w-96 bg-[var(--color-bg)] border-l border-[var(--color-border)] shadow-xl z-30 animate-slide-in-right overflow-hidden flex flex-col">
      {/* Header */}
      <div className="flex items-center justify-between px-4 py-3 border-b border-[var(--color-border)] bg-[var(--color-surface)]">
        <div className="flex items-center gap-2">
          <h3 className="text-sm font-semibold">SpiceDB Debug</h3>
          <Badge variant={enabled ? "success" : "neutral"}>
            {enabled ? "ON" : "OFF"}
          </Badge>
        </div>
        <div className="flex items-center gap-1">
          <Link
            href="/playground"
            className="text-xs px-2 py-1 rounded border border-[var(--color-border)] hover:bg-neutral-100 flex items-center gap-1"
            title="Open SpiceDB Playground"
          >
            <PencilIcon className="h-3 w-3" />
            Edit Schema
          </Link>
          <button
            onClick={toggleDebug}
            className="text-xs px-2 py-1 rounded border border-[var(--color-border)] hover:bg-neutral-100"
          >
            {enabled ? "Disable" : "Enable"}
          </button>
          <button
            onClick={clearChecks}
            className="p-1 rounded text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-neutral-100"
            title="Clear checks"
          >
            <TrashIcon className="h-4 w-4" />
          </button>
          <button
            onClick={() => setPanelOpen(false)}
            className="p-1 rounded text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-neutral-100"
          >
            <XMarkIcon className="h-4 w-4" />
          </button>
        </div>
      </div>

      {/* Content */}
      <div className="flex-1 overflow-y-auto">
        {checks.length === 0 ? (
          <div className="flex flex-col items-center justify-center h-full text-center px-4">
            <p className="text-sm text-[var(--color-text-muted)]">No authorization checks yet</p>
            <p className="text-xs text-[var(--color-text-subtle)] mt-1">
              Make API requests to see SpiceDB permission checks here
            </p>
          </div>
        ) : (
          <div className="divide-y divide-[var(--color-border)]">
            {checks.map((check, index) => (
              <div key={index} className="px-4 py-3 text-xs">
                <div className="flex items-center justify-between mb-1.5">
                  <Badge variant={check.result === "allowed" ? "success" : "danger"}>
                    {check.result.toUpperCase()}
                  </Badge>
                  <span className="text-[var(--color-text-subtle)]">
                    {check.durationMs}ms
                  </span>
                </div>
                <p className={cn(
                  "font-mono text-xs mb-1",
                  check.result === "allowed" ? "text-success-700" : "text-danger-700"
                )}>
                  {check.check}
                </p>
                {check.reason && (
                  <p className="text-[var(--color-text-muted)]">
                    Reason: {check.reason}
                  </p>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
