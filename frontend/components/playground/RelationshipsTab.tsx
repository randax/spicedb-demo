"use client";

import { useState, useCallback } from "react";
import useSWR from "swr";
import toast from "react-hot-toast";
import { swrFetcher } from "@/lib/api-client";
import { deleteRelationship } from "@/lib/playground-api";
import RelationshipTable from "./RelationshipTable";
import AddRelationshipModal from "./AddRelationshipModal";
import type { RelationshipResponse } from "@/types/playground";
import { PlusIcon, FunnelIcon } from "@heroicons/react/24/outline";

const RESOURCE_TYPES = ["", "organization", "team", "repository", "pull_request", "branch"];

export default function RelationshipsTab() {
  const [resourceType, setResourceType] = useState("");
  const [page, setPage] = useState(0);
  const [showAddModal, setShowAddModal] = useState(false);

  const queryParams = new URLSearchParams();
  if (resourceType) queryParams.set("resourceType", resourceType);
  queryParams.set("page", String(page));
  queryParams.set("size", "50");

  const { data: relationships, mutate, isLoading } = useSWR<RelationshipResponse[]>(
    `/playground/relationships?${queryParams.toString()}`,
    swrFetcher,
    { refreshInterval: 0 }
  );

  const handleDelete = useCallback(
    async (id: string) => {
      if (!confirm("Delete this relationship?")) return;
      try {
        await deleteRelationship(id);
        await mutate();
        toast.success("Relationship deleted");
      } catch (err) {
        toast.error("Failed to delete: " + (err instanceof Error ? err.message : "Unknown error"));
      }
    },
    [mutate]
  );

  const handleCreated = useCallback(async () => {
    await mutate();
    setShowAddModal(false);
    toast.success("Relationship created");
  }, [mutate]);

  return (
    <div className="flex flex-col h-full">
      {/* Toolbar */}
      <div className="flex items-center justify-between px-4 py-2 border-b border-[var(--color-border)] bg-[var(--color-bg)]">
        <div className="flex items-center gap-2">
          <FunnelIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
          <select
            value={resourceType}
            onChange={(e) => {
              setResourceType(e.target.value);
              setPage(0);
            }}
            className="text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1"
          >
            <option value="">All Types</option>
            {RESOURCE_TYPES.filter(Boolean).map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </select>
          <span className="text-xs text-[var(--color-text-muted)]">
            {relationships ? `${relationships.length} relationships` : "Loading..."}
          </span>
        </div>

        <button
          onClick={() => setShowAddModal(true)}
          className="flex items-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 transition-colors"
        >
          <PlusIcon className="h-4 w-4" />
          Add Relationship
        </button>
      </div>

      {/* Table */}
      <div className="flex-1 overflow-auto">
        {isLoading ? (
          <div className="flex items-center justify-center py-12">
            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-primary-600" />
          </div>
        ) : relationships && relationships.length > 0 ? (
          <RelationshipTable relationships={relationships} onDelete={handleDelete} />
        ) : (
          <div className="flex flex-col items-center justify-center py-12 text-center">
            <p className="text-sm text-[var(--color-text-muted)]">No relationships found</p>
            <p className="text-xs text-[var(--color-text-subtle)] mt-1">
              Create relationships to define access control
            </p>
          </div>
        )}
      </div>

      {/* Pagination */}
      {relationships && relationships.length > 0 && (
        <div className="flex items-center justify-between px-4 py-2 border-t border-[var(--color-border)]">
          <button
            onClick={() => setPage(Math.max(0, page - 1))}
            disabled={page === 0}
            className="text-sm px-3 py-1 rounded border border-[var(--color-border)] disabled:opacity-50"
          >
            Previous
          </button>
          <span className="text-xs text-[var(--color-text-muted)]">Page {page + 1}</span>
          <button
            onClick={() => setPage(page + 1)}
            disabled={relationships.length < 50}
            className="text-sm px-3 py-1 rounded border border-[var(--color-border)] disabled:opacity-50"
          >
            Next
          </button>
        </div>
      )}

      {showAddModal && (
        <AddRelationshipModal
          onCreated={handleCreated}
          onClose={() => setShowAddModal(false)}
        />
      )}
    </div>
  );
}
