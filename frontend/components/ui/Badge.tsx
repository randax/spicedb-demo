"use client";

import { cn } from "@/lib/styles";

type BadgeVariant = "success" | "danger" | "warning" | "info" | "neutral";

interface BadgeProps {
  variant?: BadgeVariant;
  kind?: "state" | "counter";
  children: React.ReactNode;
  className?: string;
}

const toneByVariant: Record<BadgeVariant, { color: string; backgroundColor: string; borderColor: string }> = {
  success: {
    color: "var(--color-success)",
    backgroundColor: "var(--badge-success-bg)",
    borderColor: "var(--badge-success-border)",
  },
  danger: {
    color: "var(--color-danger)",
    backgroundColor: "var(--badge-danger-bg)",
    borderColor: "var(--badge-danger-border)",
  },
  warning: {
    color: "var(--color-warning)",
    backgroundColor: "var(--badge-warning-bg)",
    borderColor: "var(--badge-warning-border)",
  },
  info: {
    color: "var(--color-accent)",
    backgroundColor: "var(--badge-info-bg)",
    borderColor: "var(--badge-info-border)",
  },
  neutral: {
    color: "var(--color-text-muted)",
    backgroundColor: "var(--badge-neutral-bg)",
    borderColor: "var(--badge-neutral-border)",
  },
};

export default function Badge({ variant = "neutral", kind = "state", children, className }: BadgeProps) {
  if (kind === "counter") {
    return <span className={cn("counter-pill", className)}>{children}</span>;
  }

  return (
    <span className={cn("badge", className)} style={toneByVariant[variant]}>
      {children}
    </span>
  );
}
