"use client";

import { useState, useCallback, useMemo, useRef, useEffect } from "react";
import useSWR from "swr";
import toast from "react-hot-toast";
import { swrFetcher } from "@/lib/api-client";
import { deleteRelationship } from "@/lib/playground-api";
import RelationshipTable from "./RelationshipTable";
import RelationshipGraph from "@/components/debug/RelationshipGraph";
import type { PaginatedRelationshipsResponse } from "@/types/playground";
import {
  PlusIcon,
  FunnelIcon,
  TableCellsIcon,
  ShareIcon,
  MagnifyingGlassIcon,
} from "@heroicons/react/24/outline";
import AddRelationshipModal from "./AddRelationshipModal";

const RESOURCE_TYPES = ["", "organization", "team", "repository", "pull_request", "branch"];

export default function RelationshipsTab() {
  const [resourceType, setResourceType] = useState("");
  const [page, setPage] = useState(0);
  const [showAddModal, setShowAddModal] = useState(false);
  const [viewMode, setViewMode] = useState<"table" | "graph">("table");
  const [searchText, setSearchText] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");
  const debounceRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    if (debounceRef.current) clearTimeout(debounceRef.current);
    debounceRef.current = setTimeout(() => {
      setDebouncedSearch(searchText);
      setPage(0);
    }, 300);
    return () => {
      if (debounceRef.current) clearTimeout(debounceRef.current);
    };
  }, [searchText]);

  const queryParams = new URLSearchParams();
  if (resourceType) queryParams.set("resourceType", resourceType);
  if (debouncedSearch) queryParams.set("search", debouncedSearch);
  queryParams.set("page", String(page));
  queryParams.set("size", "50");

  const { data: paginatedData, mutate, isLoading } = useSWR<PaginatedRelationshipsResponse>(
    `/playground/relationships?${queryParams.toString()}`,
    swrFetcher,
    { refreshInterval: 0 }
  );

  const relationships = paginatedData?.items;
  const total = paginatedData?.total ?? 0;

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

  const graphNodes = useMemo(() => {
    const nodeMap = new Map<string, { id: string; type: string; label: string }>();
    relationships?.forEach((rel) => {
      const resourceKey = `${rel.resourceType}:${rel.resourceId}`;
      nodeMap.set(resourceKey, {
        id: resourceKey,
        type: rel.resourceType,
        label: rel.resourceLabel || rel.resourceId,
      });
      const subjectKey = `${rel.subjectType}:${rel.subjectId}`;
      nodeMap.set(subjectKey, {
        id: subjectKey,
        type: rel.subjectType,
        label: rel.subjectLabel || rel.subjectId,
      });
    });
    return Array.from(nodeMap.values());
  }, [relationships]);

  const graphEdges = useMemo(() => {
    return (
      relationships?.map((rel) => ({
        source: `${rel.subjectType}:${rel.subjectId}`,
        target: `${rel.resourceType}:${rel.resourceId}`,
        relation: rel.relation,
      })) || []
    );
  }, [relationships]);

  const totalPages = total === -1 ? -1 : Math.ceil(total / 50);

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

          {/* Search Input */}
          <div className="relative">
            <MagnifyingGlassIcon className="absolute left-2 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-[var(--color-text-muted)]" />
            <input
              type="text"
              value={searchText}
              onChange={(e) => setSearchText(e.target.value)}
              placeholder="Search relationships..."
              className="text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] pl-7 pr-2 py-1 w-48"
            />
          </div>

          <span className="text-xs text-[var(--color-text-muted)]">
            {paginatedData
              ? relationships && relationships.length > 0
                ? total === -1
                  ? `${page * 50 + 1}-${page * 50 + relationships.length} of many relationships`
                  : `${page * 50 + 1}-${Math.min((page + 1) * 50, total)} of ${total} relationships`
                : "0 relationships"
              : "Loading..."}
          </span>

          {/* View Mode Toggle */}
          <div className="flex items-center ml-2 border border-[var(--color-border)] rounded-md overflow-hidden">
            <button
              onClick={() => setViewMode("table")}
              className={`flex items-center gap-1 px-2 py-1 text-xs transition-colors ${
                viewMode === "table"
                  ? "bg-primary-600 text-white"
                  : "hover:bg-[var(--color-surface)] text-[var(--color-text-muted)]"
              }`}
              title="Table view"
            >
              <TableCellsIcon className="h-3.5 w-3.5" />
              Table
            </button>
            <button
              onClick={() => setViewMode("graph")}
              className={`flex items-center gap-1 px-2 py-1 text-xs transition-colors ${
                viewMode === "graph"
                  ? "bg-primary-600 text-white"
                  : "hover:bg-[var(--color-surface)] text-[var(--color-text-muted)]"
              }`}
              title="Graph view"
            >
              <ShareIcon className="h-3.5 w-3.5" />
              Graph
            </button>
          </div>
        </div>

        <button
          onClick={() => setShowAddModal(true)}
          className="flex items-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 transition-colors"
        >
          <PlusIcon className="h-4 w-4" />
          Add Relationship
        </button>
      </div>

      {/* Content */}
      <div className="flex-1 overflow-auto">
        {isLoading ? (
          <div className="flex items-center justify-center py-12">
            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-primary-600" />
          </div>
        ) : relationships && relationships.length > 0 ? (
          viewMode === "table" ? (
            <RelationshipTable relationships={relationships} onDelete={handleDelete} />
          ) : (
            <div className="p-4">
              <RelationshipGraph nodes={graphNodes} edges={graphEdges} />
            </div>
          )
        ) : (
          <div className="flex flex-col items-center justify-center py-12 text-center">
            <p className="text-sm text-[var(--color-text-muted)]">No relationships found</p>
            <p className="text-xs text-[var(--color-text-subtle)] mt-1">
              {debouncedSearch
                ? "Try a different search term"
                : "Create relationships to define access control"}
            </p>
          </div>
        )}
      </div>

      {/* Pagination (only in table mode) */}
      {viewMode === "table" && relationships && relationships.length > 0 && (
        <div className="flex items-center justify-between px-4 py-2 border-t border-[var(--color-border)]">
          <button
            onClick={() => setPage(Math.max(0, page - 1))}
            disabled={page === 0}
            className="text-sm px-3 py-1 rounded border border-[var(--color-border)] disabled:opacity-50"
          >
            Previous
          </button>
          <span className="text-xs text-[var(--color-text-muted)]">
            {totalPages === -1 ? `Page ${page + 1}` : `Page ${page + 1}${totalPages > 0 ? ` of ${totalPages}` : ""}`}
          </span>
          <button
            onClick={() => setPage(page + 1)}
            disabled={relationships.length < 50 || (totalPages !== -1 && (page + 1) >= totalPages)}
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
