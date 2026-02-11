"use client";

import { useState, useCallback } from "react";
import { createRelationship, searchUsers, searchOrganizations, searchTeams, searchRepositories, searchPullRequests, searchBranches } from "@/lib/playground-api";
import type { EntityOption } from "@/types/playground";
import SearchableDropdown from "@/components/ui/SearchableDropdown";
import toast from "react-hot-toast";

const RESOURCE_TYPES = ["organization", "team", "repository", "pull_request", "branch"];
const SUBJECT_TYPES = ["user", "team", "organization", "repository", "pull_request", "branch"];

const RELATIONS_BY_TYPE: Record<string, string[]> = {
  organization: ["owner", "admin", "member", "billing"],
  team: ["organization", "child", "member"],
  repository: ["organization", "admin", "write", "read", "public_reader"],
  pull_request: ["repository", "author", "reviewer"],
  branch: ["repository", "allowed_pusher", "allowed_deleter"],
};

const ENTITY_SEARCH_MAP: Record<string, (q?: string) => Promise<EntityOption[]>> = {
  user: searchUsers,
  organization: searchOrganizations,
  team: searchTeams,
  repository: searchRepositories,
  pull_request: searchPullRequests,
  branch: searchBranches,
};

interface AddRelationshipModalProps {
  onCreated: () => void;
  onClose: () => void;
}

export default function AddRelationshipModal({ onCreated, onClose }: AddRelationshipModalProps) {
  const [resourceType, setResourceType] = useState("repository");
  const [resourceId, setResourceId] = useState("");
  const [relation, setRelation] = useState("");
  const [subjectType, setSubjectType] = useState("user");
  const [subjectId, setSubjectId] = useState("");
  const [subjectRelation, setSubjectRelation] = useState("");
  const [isCreating, setIsCreating] = useState(false);

  // Search state
  const [resourceOptions, setResourceOptions] = useState<EntityOption[]>([]);
  const [subjectOptions, setSubjectOptions] = useState<EntityOption[]>([]);
  const [resourceLoading, setResourceLoading] = useState(false);
  const [subjectLoading, setSubjectLoading] = useState(false);

  const relations = RELATIONS_BY_TYPE[resourceType] || [];

  const handleResourceSearch = useCallback(
    async (query: string) => {
      const searchFn = ENTITY_SEARCH_MAP[resourceType];
      if (!searchFn) return;
      setResourceLoading(true);
      try {
        const results = await searchFn(query || undefined);
        setResourceOptions(results);
      } catch {
        setResourceOptions([]);
      } finally {
        setResourceLoading(false);
      }
    },
    [resourceType]
  );

  const handleSubjectSearch = useCallback(
    async (query: string) => {
      const searchFn = ENTITY_SEARCH_MAP[subjectType];
      if (!searchFn) return;
      setSubjectLoading(true);
      try {
        const results = await searchFn(query || undefined);
        setSubjectOptions(results);
      } catch {
        setSubjectOptions([]);
      } finally {
        setSubjectLoading(false);
      }
    },
    [subjectType]
  );

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsCreating(true);
    try {
      await createRelationship({
        resourceType,
        resourceId,
        relation,
        subjectType,
        subjectId,
        subjectRelation: subjectRelation || undefined,
      });
      onCreated();
    } catch (err) {
      toast.error("Failed to create: " + (err instanceof Error ? err.message : "Unknown error"));
    } finally {
      setIsCreating(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div className="bg-[var(--color-bg)] rounded-lg shadow-xl w-full max-w-md mx-4 border border-[var(--color-border)]">
        <div className="px-4 py-3 border-b border-[var(--color-border)]">
          <h3 className="text-sm font-semibold">Add Relationship</h3>
        </div>

        <form onSubmit={handleSubmit} className="p-4 space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
                Resource Type
              </label>
              <select
                value={resourceType}
                onChange={(e) => {
                  setResourceType(e.target.value);
                  setRelation("");
                  setResourceId("");
                  setResourceOptions([]);
                }}
                className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5"
              >
                {RESOURCE_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
                Resource ID
              </label>
              <SearchableDropdown
                options={resourceOptions}
                value={resourceId}
                onChange={setResourceId}
                onSearch={handleResourceSearch}
                placeholder={`Search ${resourceType}s...`}
                loading={resourceLoading}
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
              Relation
            </label>
            <select
              value={relation}
              onChange={(e) => setRelation(e.target.value)}
              required
              className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5"
            >
              <option value="">Select relation...</option>
              {relations.map((rel) => (
                <option key={rel} value={rel}>
                  {rel}
                </option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
                Subject Type
              </label>
              <select
                value={subjectType}
                onChange={(e) => {
                  setSubjectType(e.target.value);
                  setSubjectId("");
                  setSubjectOptions([]);
                }}
                className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5"
              >
                {SUBJECT_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
                Subject ID
              </label>
              <SearchableDropdown
                options={subjectOptions}
                value={subjectId}
                onChange={setSubjectId}
                onSearch={handleSubjectSearch}
                placeholder={`Search ${subjectType}s...`}
                loading={subjectLoading}
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
              Subject Relation (optional)
            </label>
            <input
              type="text"
              value={subjectRelation}
              onChange={(e) => setSubjectRelation(e.target.value)}
              placeholder="e.g., effective_member"
              className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5"
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="px-3 py-1.5 text-sm rounded-md border border-[var(--color-border)] hover:bg-[var(--color-surface)]"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={isCreating || !resourceId || !relation || !subjectId}
              className="px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 disabled:opacity-50"
            >
              {isCreating ? "Creating..." : "Create"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
