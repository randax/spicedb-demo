"use client";

import { useState } from "react";

interface SaveVersionModalProps {
  onSave: (name: string, description?: string) => void;
  onClose: () => void;
}

export default function SaveVersionModal({ onSave, onClose }: SaveVersionModalProps) {
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onSave(name, description || undefined);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div className="bg-[var(--color-bg)] rounded-lg shadow-xl w-full max-w-md mx-4 border border-[var(--color-border)]">
        <div className="px-4 py-3 border-b border-[var(--color-border)]">
          <h3 className="text-sm font-semibold">Save Schema Version</h3>
        </div>

        <form onSubmit={handleSubmit} className="p-4 space-y-3">
          <div>
            <label className="block text-xs font-medium text-[var(--color-text-muted)] mb-1">
              Version Name
            </label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g., Add branch restrictions"
              required
              maxLength={200}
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
              placeholder="What changed and why..."
              rows={3}
              maxLength={1000}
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
              disabled={!name.trim()}
              className="px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 disabled:opacity-50"
            >
              Save Version
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
