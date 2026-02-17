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
  variant?: "underline";
  size?: "sm" | "md";
}

export default function Tabs({
  tabs,
  activeTab,
  onChange,
  className,
  variant = "underline",
  size = "md",
}: TabsProps) {
  const isUnderline = variant === "underline";

  return (
    <nav
      className={cn(
        "flex items-end gap-1 overflow-x-auto border-b border-[var(--color-border)]",
        className
      )}
      aria-label="Tabs"
    >
      {tabs.map((tab) => {
        const active = activeTab === tab.id;

        return (
          <button
            key={tab.id}
            type="button"
            onClick={() => onChange(tab.id)}
            className={cn(
              "-mb-px inline-flex items-center gap-2 whitespace-nowrap border-b-2 font-medium transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-focus)] focus-visible:ring-offset-2 focus-visible:ring-offset-[var(--color-bg)]",
              size === "sm" ? "px-3 py-2 text-sm" : "px-4 py-2.5 text-sm",
              isUnderline &&
                (active
                  ? "border-[var(--color-accent)] text-[var(--color-text)]"
                  : "border-transparent text-[var(--color-text-muted)] hover:border-[var(--color-border)] hover:text-[var(--color-text)]")
            )}
            aria-current={active ? "page" : undefined}
          >
            {tab.icon}
            {tab.label}
            {tab.count !== undefined && (
              <span
                className={cn(
                  "counter-pill",
                  active && "bg-[var(--color-accent-muted)] text-[var(--color-accent)]"
                )}
              >
                {tab.count}
              </span>
            )}
          </button>
        );
      })}
    </nav>
  );
}
