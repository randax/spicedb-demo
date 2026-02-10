"use client";

import { cn } from "@/lib/styles";

interface Tab {
  id: string;
  label: string;
  count?: number;
  icon?: React.ReactNode;
}

interface TabsProps {
  tabs: Tab[];
  activeTab: string;
  onChange: (tabId: string) => void;
  className?: string;
}

export default function Tabs({ tabs, activeTab, onChange, className }: TabsProps) {
  return (
    <nav className={cn("flex border-b border-[var(--color-border)] gap-0", className)} aria-label="Tabs">
      {tabs.map((tab) => (
        <button
          key={tab.id}
          onClick={() => onChange(tab.id)}
          className={cn(
            "flex items-center gap-2 px-4 py-2 text-sm font-medium border-b-2 -mb-px transition-colors",
            activeTab === tab.id
              ? "border-primary-500 text-[var(--color-text)]"
              : "border-transparent text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:border-neutral-300"
          )}
          aria-current={activeTab === tab.id ? "page" : undefined}
        >
          {tab.icon}
          {tab.label}
          {tab.count !== undefined && (
            <span className={cn(
              "rounded-full px-2 py-0.5 text-xs",
              activeTab === tab.id ? "bg-primary-100 text-primary-700" : "bg-neutral-100 text-neutral-600"
            )}>
              {tab.count}
            </span>
          )}
        </button>
      ))}
    </nav>
  );
}
