"use client";

import { useState } from "react";
import { createRelationship } from "@/lib/playground-api";
import toast from "react-hot-toast";

const RESOURCE_TYPES = ["organization", "team", "repository", "pull_request", "branch"];
const SUBJECT_TYPES = ["user", "team"];

const RELATIONS_BY_TYPE: Record<string, string[]> = {
  organization: ["owner", "admin", "member", "billing"],
  team: ["organization", "child", "member"],
  repository: ["organization", "admin", "write", "read", "public_reader"],
  pull_request: ["repository", "author", "reviewer"],
  branch: ["repository", "allowed_pusher", "allowed_deleter"],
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

  const relations = RELATIONS_BY_TYPE[resourceType] || [];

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
              <input
                type="text"
                value={resourceId}
                onChange={(e) => setResourceId(e.target.value)}
                placeholder="e.g., backend-api"
                required
                className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5"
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
                onChange={(e) => setSubjectType(e.target.value)}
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
              <input
                type="text"
                value={subjectId}
                onChange={(e) => setSubjectId(e.target.value)}
                placeholder="e.g., alice"
                required
                className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5"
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
              disabled={isCreating}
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
