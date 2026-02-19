"use client";

import { useState, useCallback, useEffect } from "react";
import {
  checkPermission,
  searchUsers,
  searchOrganizations,
  searchTeams,
  searchRepositories,
  getSchemaPermissions,
} from "@/lib/playground-api";
import { PLAYGROUND_SCHEMA_ROLLBACK_EVENT } from "@/lib/playground-events";
import type { PermissionCheckResponse, EntityOption } from "@/types/playground";
import SearchableDropdown from "@/components/ui/SearchableDropdown";
import {
  ShieldCheckIcon,
  CheckCircleIcon,
  XCircleIcon,
  TrashIcon,
  ClockIcon,
} from "@heroicons/react/24/outline";

const SUBJECT_TYPES = ["user", "team", "organization", "repository"];
const RESOURCE_TYPES = ["repository", "organization", "team", "pull_request", "branch"];

const ENTITY_SEARCH_MAP: Record<string, (q?: string) => Promise<EntityOption[]>> = {
  user: searchUsers,
  organization: searchOrganizations,
  team: searchTeams,
  repository: searchRepositories,
};

interface HistoryEntry {
  subject: string;
  subjectDisplay: string;
  permission: string;
  resource: string;
  resourceDisplay: string;
  result: PermissionCheckResponse;
  timestamp: number;
}

export default function PermissionTester() {
  const [subjectType, setSubjectType] = useState("user");
  const [subjectId, setSubjectId] = useState("");
  const [subjectRelation, setSubjectRelation] = useState("");
  const [permission, setPermission] = useState("");
  const [resourceType, setResourceType] = useState("repository");
  const [resourceId, setResourceId] = useState("");
  const [isChecking, setIsChecking] = useState(false);
  const [currentResult, setCurrentResult] = useState<PermissionCheckResponse | null>(null);
  const [history, setHistory] = useState<HistoryEntry[]>([]);

  // Entity search state
  const [subjectOptions, setSubjectOptions] = useState<EntityOption[]>([]);
  const [resourceOptions, setResourceOptions] = useState<EntityOption[]>([]);
  const [subjectLabelById, setSubjectLabelById] = useState<Record<string, string>>({});
  const [resourceLabelById, setResourceLabelById] = useState<Record<string, string>>({});
  const [subjectLoading, setSubjectLoading] = useState(false);
  const [resourceLoading, setResourceLoading] = useState(false);

  // Permission dropdown state
  const [availablePermissions, setAvailablePermissions] = useState<string[]>([]);

  const refreshPermissions = useCallback(() => {
    if (!resourceType) {
      setAvailablePermissions([]);
      return;
    }

    getSchemaPermissions(resourceType)
      .then((permissions) => {
        setAvailablePermissions(permissions);
        if (permission && !permissions.includes(permission)) {
          setPermission("");
        }
      })
      .catch(() => {
        setAvailablePermissions([]);
        setPermission("");
      });
  }, [resourceType, permission]);

  // Fetch permissions when resourceType changes
  useEffect(() => {
    refreshPermissions();
  }, [refreshPermissions]);

  useEffect(() => {
    const handleSchemaRollback = () => {
      refreshPermissions();
    };

    window.addEventListener(PLAYGROUND_SCHEMA_ROLLBACK_EVENT, handleSchemaRollback);
    return () => {
      window.removeEventListener(PLAYGROUND_SCHEMA_ROLLBACK_EVENT, handleSchemaRollback);
    };
  }, [refreshPermissions]);

  const handleSubjectSearch = useCallback(
    async (query: string) => {
      const searchFn = ENTITY_SEARCH_MAP[subjectType];
      if (!searchFn) return;
      setSubjectLoading(true);
      try {
        const results = await searchFn(query || undefined);
        setSubjectOptions(results);
        setSubjectLabelById((prev) => {
          const next = { ...prev };
          for (const option of results) {
            next[option.id] = option.label;
          }
          return next;
        });
      } catch {
        setSubjectOptions([]);
      } finally {
        setSubjectLoading(false);
      }
    },
    [subjectType]
  );

  const handleResourceSearch = useCallback(
    async (query: string) => {
      const searchFn = ENTITY_SEARCH_MAP[resourceType];
      if (!searchFn) return;
      setResourceLoading(true);
      try {
        const results = await searchFn(query || undefined);
        setResourceOptions(results);
        setResourceLabelById((prev) => {
          const next = { ...prev };
          for (const option of results) {
            next[option.id] = option.label;
          }
          return next;
        });
      } catch {
        setResourceOptions([]);
      } finally {
        setResourceLoading(false);
      }
    },
    [resourceType]
  );

  const buildSubjectString = () => {
    let s = `${subjectType}:${subjectId}`;
    if (subjectRelation) s += `#${subjectRelation}`;
    return s;
  };

  const buildResourceString = () => `${resourceType}:${resourceId}`;

  const handleCheck = useCallback(async () => {
    if (!subjectId || !permission || !resourceId) return;
    setIsChecking(true);
    const subject = buildSubjectString();
    const resource = buildResourceString();
    const subjectDisplay = `${subjectType}:${subjectLabelById[subjectId] || subjectId}${subjectRelation ? `#${subjectRelation}` : ""}`;
    const resourceDisplay = `${resourceType}:${resourceLabelById[resourceId] || resourceId}`;
    try {
      const result = await checkPermission({ subject, permission, resource });
      setCurrentResult(result);
      setHistory((prev) => [
        { subject, subjectDisplay, permission, resource, resourceDisplay, result, timestamp: Date.now() },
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
  }, [
    subjectType,
    subjectId,
    subjectRelation,
    permission,
    resourceType,
    resourceId,
    subjectLabelById,
    resourceLabelById,
  ]);

  const handleRerun = useCallback((entry: HistoryEntry) => {
    // Parse subject back into components
    const [sType, rest] = entry.subject.split(":", 2);
    if (rest?.includes("#")) {
      const [sId, sRel] = rest.split("#", 2);
      setSubjectType(sType);
      setSubjectId(sId);
      setSubjectRelation(sRel);
    } else {
      setSubjectType(sType);
      setSubjectId(rest || "");
      setSubjectRelation("");
    }
    setPermission(entry.permission);
    // Parse resource
    const [rType, rId] = entry.resource.split(":", 2);
    setResourceType(rType);
    setResourceId(rId || "");
  }, []);

  return (
    <div className="flex h-full">
      {/* Query Builder */}
      <div className="w-80 border-r border-[var(--color-border)] p-3 flex flex-col gap-2">
        <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--color-text-muted)] mb-1">
          <ShieldCheckIcon className="h-4 w-4" />
          Permission Check
        </div>

        {/* Subject */}
        <div>
          <label className="block text-xs text-[var(--color-text-muted)] mb-0.5">Subject Type</label>
          <select
            value={subjectType}
            onChange={(e) => {
              setSubjectType(e.target.value);
              setSubjectId("");
              setSubjectOptions([]);
            }}
            className="w-full text-sm rounded border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1"
          >
            {SUBJECT_TYPES.map((t) => (
              <option key={t} value={t}>{t}</option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-xs text-[var(--color-text-muted)] mb-0.5">Subject ID</label>
          <SearchableDropdown
            options={subjectOptions}
            value={subjectId}
            onChange={setSubjectId}
            onSearch={handleSubjectSearch}
            placeholder={`Search ${subjectType}s...`}
            loading={subjectLoading}
          />
        </div>

        <div>
          <label className="block text-xs text-[var(--color-text-muted)] mb-0.5">
            Subject Relation (optional)
          </label>
          <input
            type="text"
            value={subjectRelation}
            onChange={(e) => setSubjectRelation(e.target.value)}
            placeholder="e.g., effective_member"
            className="w-full text-sm rounded border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1"
          />
        </div>

        {/* Permission */}
        <div>
          <label className="block text-xs text-[var(--color-text-muted)] mb-0.5">
            Permission
          </label>
          {availablePermissions.length > 0 ? (
            <select
              value={permission}
              onChange={(e) => setPermission(e.target.value)}
              className="w-full text-sm rounded border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1"
            >
              <option value="">Select permission...</option>
              {availablePermissions.map((p) => (
                <option key={p} value={p}>{p}</option>
              ))}
            </select>
          ) : (
            <input
              type="text"
              value={permission}
              onChange={(e) => setPermission(e.target.value)}
              placeholder="push"
              className="w-full text-sm rounded border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1"
            />
          )}
        </div>

        {/* Resource */}
        <div>
          <label className="block text-xs text-[var(--color-text-muted)] mb-0.5">Resource Type</label>
          <select
            value={resourceType}
            onChange={(e) => {
              setResourceType(e.target.value);
              setResourceId("");
              setResourceOptions([]);
              setPermission("");
            }}
            className="w-full text-sm rounded border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1"
          >
            {RESOURCE_TYPES.map((t) => (
              <option key={t} value={t}>{t}</option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-xs text-[var(--color-text-muted)] mb-0.5">Resource ID</label>
          <SearchableDropdown
            options={resourceOptions}
            value={resourceId}
            onChange={setResourceId}
            onSearch={handleResourceSearch}
            placeholder={`Search ${resourceType}s...`}
            loading={resourceLoading}
          />
        </div>

        <button
          onClick={handleCheck}
          disabled={isChecking || !subjectId || !permission || !resourceId}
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
                <span className="flex items-center gap-1 text-sm font-semibold text-[var(--color-success)]">
                  <CheckCircleIcon className="h-5 w-5" />
                  ALLOWED
                </span>
              ) : (
                <span className="flex items-center gap-1 text-sm font-semibold text-[var(--color-danger)]">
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
                  <CheckCircleIcon className="h-4 w-4 text-[var(--color-success)] flex-shrink-0" />
                ) : (
                  <XCircleIcon className="h-4 w-4 text-[var(--color-danger)] flex-shrink-0" />
                )}
                <span className="text-xs font-mono truncate">
                  {entry.subjectDisplay} {entry.permission} {entry.resourceDisplay}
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
