"use client";

import { cn } from "@/lib/styles";

interface AvatarProps {
  src?: string | null;
  name: string;
  size?: "sm" | "md" | "lg";
  className?: string;
}

function getInitials(name: string): string {
  return name
    .split(" ")
    .filter(Boolean)
    .map((part) => part[0])
    .join("")
    .toUpperCase()
    .slice(0, 2);
}

export default function Avatar({ src, name, size = "md", className }: AvatarProps) {
  const sizes = {
    sm: "h-5 w-5 text-[10px]",
    md: "h-7 w-7 text-xs",
    lg: "h-8 w-8 text-sm",
  };

  if (src) {
    return (
      <img
        src={src}
        alt={name}
        className={cn("rounded-full border border-[var(--color-border)] object-cover", sizes[size], className)}
      />
    );
  }

  return (
    <div
      className={cn(
        "flex items-center justify-center rounded-full border border-[var(--color-border)] bg-[var(--color-bg-subtle)] font-medium text-[var(--color-text-muted)]",
        sizes[size],
        className
      )}
      title={name}
    >
      {getInitials(name)}
    </div>
  );
}
