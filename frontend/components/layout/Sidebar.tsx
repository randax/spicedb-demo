"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/styles";

interface SidebarLink {
  href: string;
  label: string;
  icon?: React.ReactNode;
}

interface SidebarProps {
  title?: string;
  links: SidebarLink[];
  className?: string;
}

export default function Sidebar({ title, links, className }: SidebarProps) {
  const pathname = usePathname();

  return (
    <aside className={cn("w-64 shrink-0", className)}>
      {title && (
        <h3 className="px-3 mb-2 text-xs font-semibold uppercase tracking-wider text-[var(--color-text-muted)]">
          {title}
        </h3>
      )}
      <nav className="space-y-0.5" aria-label="Sidebar">
        {links.map((link) => (
          <Link
            key={link.href}
            href={link.href}
            className={cn(
              "flex items-center gap-2 px-3 py-2 rounded-md text-sm transition-colors",
              pathname === link.href
                ? "bg-[var(--color-surface)] text-[var(--color-text)] font-medium"
                : "text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-[var(--color-surface)]"
            )}
          >
            {link.icon}
            {link.label}
          </Link>
        ))}
      </nav>
    </aside>
  );
}
