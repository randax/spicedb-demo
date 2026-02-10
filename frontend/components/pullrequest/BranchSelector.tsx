"use client";

import { useState } from "react";
import type { BranchResponse } from "@/types/api";
import Input from "@/components/ui/Input";
import { ChevronDownIcon } from "@heroicons/react/24/outline";

interface BranchSelectorProps {
  branches: BranchResponse[];
  selected: string;
  onChange: (branch: string) => void;
  label?: string;
}

export default function BranchSelector({ branches, selected, onChange, label }: BranchSelectorProps) {
  const [open, setOpen] = useState(false);
  const [search, setSearch] = useState("");

  const filtered = branches.filter((b) =>
    b.name.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div className="relative">
      {label && <label className="block text-sm font-medium mb-1">{label}</label>}
      <button
        onClick={() => setOpen(!open)}
        className="input-field flex items-center justify-between w-full"
      >
        <span className="text-sm">{selected || "Select branch..."}</span>
        <ChevronDownIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
      </button>

      {open && (
        <div className="absolute z-50 mt-1 w-full card shadow-lg max-h-60 overflow-hidden">
          <div className="p-2 border-b border-[var(--color-border)]">
            <Input
              placeholder="Filter branches..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="text-sm"
            />
          </div>
          <div className="overflow-y-auto max-h-48">
            {filtered.map((branch) => (
              <button
                key={branch.name}
                onClick={() => {
                  onChange(branch.name);
                  setOpen(false);
                  setSearch("");
                }}
                className={`w-full text-left px-3 py-2 text-sm hover:bg-[var(--color-surface)] ${
                  branch.name === selected ? "bg-primary-50 text-primary-700" : ""
                }`}
              >
                {branch.name}
                {branch.isDefault && (
                  <span className="ml-2 text-xs text-[var(--color-text-subtle)]">default</span>
                )}
              </button>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
