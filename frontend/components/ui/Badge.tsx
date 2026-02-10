"use client";

import { cn } from "@/lib/styles";

interface BadgeProps {
  variant?: "success" | "danger" | "warning" | "info" | "neutral";
  children: React.ReactNode;
  className?: string;
}

export default function Badge({ variant = "neutral", children, className }: BadgeProps) {
  const variants = {
    success: "bg-success-50 text-success-700 border border-success-500/20",
    danger: "bg-danger-50 text-danger-700 border border-danger-500/20",
    warning: "bg-warning-50 text-warning-700 border border-warning-500/20",
    info: "bg-primary-50 text-primary-700 border border-primary-500/20",
    neutral: "bg-neutral-100 text-neutral-700 border border-neutral-300",
  };

  return (
    <span className={cn("inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium", variants[variant], className)}>
      {children}
    </span>
  );
}
