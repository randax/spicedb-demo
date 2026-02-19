"use client";

import { useState } from "react";
import { createAssertion } from "@/lib/playground-api";
import toast from "react-hot-toast";

interface AddAssertionModalProps {
  onCreated: () => void;
  onClose: () => void;
}

export default function AddAssertionModal({ onCreated, onClose }: AddAssertionModalProps) {
  const [assertionType, setAssertionType] = useState<"assertTrue" | "assertFalse">("assertTrue");
  const [subject, setSubject] = useState("user:");
  const [permission, setPermission] = useState("");
  const [resource, setResource] = useState("");
  const [description, setDescription] = useState("");
  const [isCreating, setIsCreating] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsCreating(true);
    try {
      await createAssertion({
        assertionType,
        subject,
        permission,
        resource,
        description: description || undefined,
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
          <h3 className="text-sm font-semibold">Add Assertion</h3>
        </div>

        <form onSubmit={handleSubmit} className="p-4 space-y-3">
          <div>
            <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
              Assertion Type
            </label>
            <div className="flex gap-3">
              <label className="flex items-center gap-1.5 text-sm cursor-pointer">
                <input
                  type="radio"
                  name="assertionType"
                  value="assertTrue"
                  checked={assertionType === "assertTrue"}
                  onChange={() => setAssertionType("assertTrue")}
                  className="accent-success-600"
                />
                <span className="text-[var(--color-success)]">assertTrue</span>
                <span className="text-xs text-[var(--color-text-muted)]">(expect allowed)</span>
              </label>
              <label className="flex items-center gap-1.5 text-sm cursor-pointer">
                <input
                  type="radio"
                  name="assertionType"
                  value="assertFalse"
                  checked={assertionType === "assertFalse"}
                  onChange={() => setAssertionType("assertFalse")}
                  className="accent-danger-600"
                />
                <span className="text-[var(--color-danger)]">assertFalse</span>
                <span className="text-xs text-[var(--color-text-muted)]">(expect denied)</span>
              </label>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
              Subject
            </label>
            <input
              type="text"
              value={subject}
              onChange={(e) => setSubject(e.target.value)}
              placeholder="user:alice"
              required
              className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
              Permission
            </label>
            <input
              type="text"
              value={permission}
              onChange={(e) => setPermission(e.target.value)}
              placeholder="push"
              required
              className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
              Resource
            </label>
            <input
              type="text"
              value={resource}
              onChange={(e) => setResource(e.target.value)}
              placeholder="repository:backend-api"
              required
              className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
              Description (optional)
            </label>
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Why this assertion matters..."
              rows={2}
              className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5 resize-none"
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
