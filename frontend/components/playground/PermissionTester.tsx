"use client";

import { useState, useCallback } from "react";
import { checkPermission } from "@/lib/playground-api";
import type { PermissionCheckResponse } from "@/types/playground";
import {
  ShieldCheckIcon,
  CheckCircleIcon,
  XCircleIcon,
  TrashIcon,
  ClockIcon,
} from "@heroicons/react/24/outline";

interface HistoryEntry {
  subject: string;
  permission: string;
  resource: string;
  result: PermissionCheckResponse;
  timestamp: number;
}

export default function PermissionTester() {
  const [subject, setSubject] = useState("user:");
  const [permission, setPermission] = useState("");
  const [resource, setResource] = useState("");
  const [isChecking, setIsChecking] = useState(false);
  const [currentResult, setCurrentResult] = useState<PermissionCheckResponse | null>(null);
  const [history, setHistory] = useState<HistoryEntry[]>([]);

  const handleCheck = useCallback(async () => {
    if (!subject || !permission || !resource) return;
    setIsChecking(true);
    try {
      const result = await checkPermission({ subject, permission, resource });
      setCurrentResult(result);
      setHistory((prev) => [
        { subject, permission, resource, result, timestamp: Date.now() },
        ...prev.slice(0, 19),
      ]);
    } catch (err) {
      setCurrentResult({
        allowed: false,
        reason: "Check failed: " + (err instanceof Error ? err.message : "Unknown error"),
        permissionPath: [],
        durationMs: 0,
      });
    } finally {
      setIsChecking(false);
    }
  }, [subject, permission, resource]);

  const handleRerun = useCallback(
    (entry: HistoryEntry) => {
      setSubject(entry.subject);
      setPermission(entry.permission);
      setResource(entry.resource);
    },
    []
  );

  return (
    <div className="flex h-full">
      {/* Query Builder */}
      <div className="w-80 border-r border-[var(--color-border)] p-3 flex flex-col gap-2">
        <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--color-text-muted)] mb-1">
          <ShieldCheckIcon className="h-4 w-4" />
          Permission Check
        </div>

        <div>
          <label className="block text-xs text-[var(--color-text-muted)] mb-0.5">Subject</label>
          <input
            type="text"
            value={subject}
            onChange={(e) => setSubject(e.target.value)}
            placeholder="user:alice or team:engineering#effective_member"
            className="w-full text-sm rounded border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1"
          />
        </div>

        <div>
          <label className="block text-xs text-[var(--color-text-muted)] mb-0.5">
            Permission
          </label>
          <input
            type="text"
            value={permission}
            onChange={(e) => setPermission(e.target.value)}
            placeholder="push"
            className="w-full text-sm rounded border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1"
          />
        </div>

        <div>
          <label className="block text-xs text-[var(--color-text-muted)] mb-0.5">
            Resource
          </label>
          <input
            type="text"
            value={resource}
            onChange={(e) => setResource(e.target.value)}
            placeholder="repository:backend-api"
            className="w-full text-sm rounded border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1"
          />
        </div>

        <button
          onClick={handleCheck}
          disabled={isChecking || !subject || !permission || !resource}
          className="w-full flex items-center justify-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 disabled:opacity-50 mt-1"
        >
          {isChecking ? (
            <span className="animate-spin h-4 w-4 border-2 border-white border-t-transparent rounded-full" />
          ) : (
            <ShieldCheckIcon className="h-4 w-4" />
          )}
          Check Permission
        </button>

        {/* Result */}
        {currentResult && (
          <div className="mt-2 p-2 rounded-md border border-[var(--color-border)]">
            <div className="flex items-center gap-2 mb-1">
              {currentResult.allowed ? (
                <span className="flex items-center gap-1 text-sm font-semibold text-success-700">
                  <CheckCircleIcon className="h-5 w-5" />
                  ALLOWED
                </span>
              ) : (
                <span className="flex items-center gap-1 text-sm font-semibold text-danger-700">
                  <XCircleIcon className="h-5 w-5" />
                  DENIED
                </span>
              )}
              <span className="text-xs text-[var(--color-text-muted)]">
                {currentResult.durationMs}ms
              </span>
            </div>
            <p className="text-xs text-[var(--color-text-muted)] break-words">
              {currentResult.reason}
            </p>
          </div>
        )}
      </div>

      {/* History */}
      <div className="flex-1 overflow-auto">
        <div className="flex items-center justify-between px-3 py-2 border-b border-[var(--color-border)]">
          <span className="text-xs font-medium text-[var(--color-text-muted)]">
            <ClockIcon className="h-3.5 w-3.5 inline mr-1" />
            Check History ({history.length})
          </span>
          {history.length > 0 && (
            <button
              onClick={() => setHistory([])}
              className="text-xs text-[var(--color-text-muted)] hover:text-[var(--color-text)]"
            >
              <TrashIcon className="h-3.5 w-3.5 inline mr-0.5" />
              Clear
            </button>
          )}
        </div>
        <div className="divide-y divide-[var(--color-border)]">
          {history.map((entry, i) => (
            <button
              key={i}
              onClick={() => handleRerun(entry)}
              className="w-full text-left px-3 py-2 hover:bg-[var(--color-surface)] transition-colors"
            >
              <div className="flex items-center gap-2">
                {entry.result.allowed ? (
                  <CheckCircleIcon className="h-4 w-4 text-success-600 flex-shrink-0" />
                ) : (
                  <XCircleIcon className="h-4 w-4 text-danger-600 flex-shrink-0" />
                )}
                <span className="text-xs font-mono truncate">
                  {entry.subject} {entry.permission} {entry.resource}
                </span>
                <span className="text-xs text-[var(--color-text-muted)] ml-auto flex-shrink-0">
                  {entry.result.durationMs}ms
                </span>
              </div>
            </button>
          ))}
          {history.length === 0 && (
            <div className="text-center py-8 text-xs text-[var(--color-text-muted)]">
              Run a permission check to see history
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
