"use client";

import { cn } from "@/lib/styles";

interface CardProps {
  header?: React.ReactNode;
  footer?: React.ReactNode;
  className?: string;
  bodyClassName?: string;
  children: React.ReactNode;
}

export default function Card({ header, footer, className, bodyClassName, children }: CardProps) {
  return (
    <section className={cn("card overflow-hidden", className)}>
      {header && (
        <div className="border-b border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-4 py-3 text-sm font-medium text-[var(--color-text)]">
          {header}
        </div>
      )}
      <div className={cn("px-4 py-4", bodyClassName)}>{children}</div>
      {footer && (
        <div className="border-t border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-4 py-3 text-sm">
          {footer}
        </div>
      )}
    </section>
  );
}
