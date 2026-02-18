"use client";

import { useState, useEffect, useMemo } from "react";
import Link from "next/link";
import Modal from "@/components/ui/Modal";
import RelationshipGraph from "./RelationshipGraph";
import LoadingSpinner from "@/components/ui/LoadingSpinner";
import { useApiClient } from "@/lib/use-api-client";
import type { RelationshipGraphResponse } from "@/types/api";
import type { PermissionCheckResponse } from "@/types/playground";
import toast from "react-hot-toast";
import {
  type GraphPreviewSubject,
} from "@/lib/relationship-graph-preview";

interface RelationshipGraphModalProps {
  open: boolean;
  onClose: () => void;
  resourceType: string;
  resourceId: string;
  resourceName: string;
  subject?: GraphPreviewSubject;
  summary?: string;
}

export default function RelationshipGraphModal({
  open,
  onClose,
  resourceType,
  resourceId,
  resourceName,
  subject,
  summary,
}: RelationshipGraphModalProps) {
  const { get, post } = useApiClient();
  const [baseData, setBaseData] = useState<RelationshipGraphResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [permissionChecks, setPermissionChecks] = useState<
    Array<PermissionCheckResponse & { permission: string }>
  >([]);
  const [loadingChecks, setLoadingChecks] = useState(false);

  useEffect(() => {
    if (!open) return;

    setLoading(true);
    setError(null);
    setBaseData(null);
    const params = new URLSearchParams();
    if (subject?.type) params.set("subjectType", subject.type);
    if (subject?.id) params.set("subjectId", subject.id);
    const query = params.toString();
    const path = `/debug/relationships/${resourceType}/${resourceId}${query ? `?${query}` : ""}`;

    get<RelationshipGraphResponse>(path)
      .then((res) => setBaseData(res.data))
      .catch((err) => {
        const message = err.message || "Failed to load relationship graph";
        setError(message);
        toast.error(message);
      })
      .finally(() => setLoading(false));
  }, [open, resourceType, resourceId, subject?.type, subject?.id, get]);

  const resolvedSubject = useMemo(() => {
    if (subject) return subject;
    const highlightedUser = baseData?.nodes.find((node) => node.type === "user" && node.highlighted);
    if (!highlightedUser) return null;
    const separator = highlightedUser.id.indexOf(":");
    if (separator < 0) return null;
    return {
      type: highlightedUser.id.slice(0, separator),
      id: highlightedUser.id.slice(separator + 1),
      label: highlightedUser.label,
    };
  }, [subject, baseData]);

  const checkPermissions = useMemo(
    () => (summary || "")
      .split(",")
      .map((permission) => permission.trim())
      .filter(Boolean),
    [summary]
  );

  useEffect(() => {
    if (!open || !resolvedSubject || checkPermissions.length === 0) {
      setPermissionChecks([]);
      setLoadingChecks(false);
      return;
    }

    let cancelled = false;
    setLoadingChecks(true);

    void Promise.all(
      checkPermissions.map(async (permission) => {
        const res = await post<PermissionCheckResponse>("/playground/check", {
          subject: `${resolvedSubject.type}:${resolvedSubject.id}`,
          permission,
          resource: `${resourceType}:${resourceId}`,
        });
        return {
          permission,
          ...res.data,
        };
      })
    )
      .then((checks) => {
        if (!cancelled) {
          setPermissionChecks(checks);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setPermissionChecks([]);
          toast.error("Failed to evaluate live SpiceDB permissions");
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoadingChecks(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [open, resolvedSubject, checkPermissions, post, resourceType, resourceId]);

  const renderedSubject = resolvedSubject?.label
    || (resolvedSubject ? `${resolvedSubject.type}/${resolvedSubject.id}` : "Current user");

  const graphData = useMemo(() => {
    if (!baseData) {
      return null;
    }

    const hasPermissionChecks = checkPermissions.length > 0;
    if (!hasPermissionChecks || loadingChecks || permissionChecks.length === 0) {
      return baseData;
    }

    const hasAllowedPermission = permissionChecks.some((check) => check.allowed);
    if (hasAllowedPermission) {
      return baseData;
    }

    const rootNodeId = `${resourceType}:${resourceId}`;
    const subjectNodeId = resolvedSubject
      ? `${resolvedSubject.type}:${resolvedSubject.id}`
      : null;

    return {
      nodes: baseData.nodes.map((node) => ({
        ...node,
        highlighted: node.id === rootNodeId || node.id === subjectNodeId,
      })),
      edges: baseData.edges.map((edge) => ({
        ...edge,
        highlighted: false,
      })),
    };
  }, [
    baseData,
    checkPermissions,
    loadingChecks,
    permissionChecks,
    resourceId,
    resourceType,
    resolvedSubject,
  ]);

  return (
    <Modal open={open} onClose={onClose} title={`Relationships: ${resourceName}`} size="xl">
      <p className="text-sm text-[var(--color-text-muted)] mb-4">
        This graph shows how permissions flow from users through teams and organizations to
        the target resource.
      </p>
      <div className="mb-4 space-y-1 text-xs text-[var(--color-text-muted)]">
        <p>
          Preview subject: <span className="font-medium text-[var(--color-text)]">{renderedSubject}</span>
        </p>
        {summary && <p>Requested permissions: {summary}</p>}
      </div>
      {loading ? (
        <div className="flex justify-center py-12">
          <LoadingSpinner />
        </div>
      ) : error ? (
        <div className="text-center py-8 text-sm text-danger-600">{error}</div>
      ) : graphData ? (
        <>
          {summary && (
            <div className="mb-3 rounded-md border border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-3 py-2">
              <div className="mb-1 text-xs font-semibold text-[var(--color-text)]">
                Live SpiceDB Permission Checks
              </div>
              {loadingChecks ? (
                <div className="text-xs text-[var(--color-text-muted)]">Checking permissions...</div>
              ) : permissionChecks.length > 0 ? (
                <>
                  <div className="flex flex-wrap gap-2">
                    {permissionChecks.map((check) => (
                      <span
                        key={check.permission}
                        className={`rounded px-2 py-1 text-xs font-medium ${
                          check.allowed
                            ? "bg-success-100 text-success-800"
                            : "bg-danger-100 text-danger-800"
                        }`}
                        title={check.reason}
                      >
                        {check.permission}: {check.allowed ? "allowed" : "denied"}
                      </span>
                    ))}
                  </div>
                  {!permissionChecks.some((check) => check.allowed) && (
                    <p className="mt-2 text-xs text-[var(--color-text-muted)]">
                      No currently granted SpiceDB path exists for the requested permissions.
                    </p>
                  )}
                </>
              ) : (
                <div className="text-xs text-[var(--color-text-muted)]">
                  No permission checks available.
                </div>
              )}
            </div>
          )}
          <RelationshipGraph nodes={graphData.nodes} edges={graphData.edges} />
          <div className="mt-4 flex justify-end">
            <Link
              href={`/playground?tab=relationships&resourceType=${resourceType}`}
              className="text-xs px-3 py-1.5 rounded-md border border-[var(--color-border)] hover:bg-[var(--color-surface)] transition-colors"
              onClick={onClose}
            >
              Explore in Playground
            </Link>
          </div>
        </>
      ) : null}
    </Modal>
  );
}
