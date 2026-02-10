"use client";

import { BugAntIcon } from "@heroicons/react/24/outline";
import { cn } from "@/lib/styles";

interface DebugToggleProps {
  active: boolean;
  onClick: () => void;
}

export default function DebugToggle({ active, onClick }: DebugToggleProps) {
  return (
    <button
      onClick={onClick}
      className={cn(
        "p-1.5 rounded-md transition-colors",
        active
          ? "bg-primary-100 text-primary-700"
          : "text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-[var(--color-surface)]"
      )}
      aria-label="Toggle debug panel"
      title="SpiceDB Debug Panel"
    >
      <BugAntIcon className="h-5 w-5" />
    </button>
  );
}
