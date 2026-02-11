"use client";

import { useState, useEffect } from "react";
import Link from "next/link";
import Modal from "@/components/ui/Modal";
import RelationshipGraph from "./RelationshipGraph";
import LoadingSpinner from "@/components/ui/LoadingSpinner";
import { useApiClient } from "@/lib/use-api-client";
import type { RelationshipGraphResponse } from "@/types/api";

interface RelationshipGraphModalProps {
  open: boolean;
  onClose: () => void;
  resourceType: string;
  resourceId: string;
  resourceName: string;
}

export default function RelationshipGraphModal({
  open,
  onClose,
  resourceType,
  resourceId,
  resourceName,
}: RelationshipGraphModalProps) {
  const { get } = useApiClient();
  const [data, setData] = useState<RelationshipGraphResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!open) return;

    setLoading(true);
    setError(null);
    get<RelationshipGraphResponse>(`/debug/relationships/${resourceType}/${resourceId}`)
      .then((res) => setData(res.data))
      .catch((err) => setError(err.message || "Failed to load relationship graph"))
      .finally(() => setLoading(false));
  }, [open, resourceType, resourceId, get]);

  const highlightedUserId = data?.nodes.find((n) => n.type === "user" && n.highlighted)?.id;

  return (
    <Modal open={open} onClose={onClose} title={`Relationships: ${resourceName}`} size="xl">
      <p className="text-sm text-[var(--color-text-muted)] mb-4">
        This graph shows how permissions flow from users through teams and organizations
        to the target resource. Your access path is highlighted.
      </p>
      {loading ? (
        <div className="flex justify-center py-12">
          <LoadingSpinner />
        </div>
      ) : error ? (
        <div className="text-center py-8 text-sm text-danger-600">{error}</div>
      ) : data ? (
        <>
          <RelationshipGraph
            nodes={data.nodes}
            edges={data.edges}
            highlightUserId={highlightedUserId}
          />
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
