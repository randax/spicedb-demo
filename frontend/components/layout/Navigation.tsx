"use client";

import { useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { signOut, useSession } from "next-auth/react";
import {
  Bars3Icon,
  XMarkIcon,
  HomeIcon,
  BuildingOfficeIcon,
  FolderIcon,
  CodeBracketIcon,
  BellIcon,
  BeakerIcon,
} from "@heroicons/react/24/outline";
import { cn } from "@/lib/styles";
import Avatar from "@/components/ui/Avatar";
import Dropdown from "@/components/ui/Dropdown";
import { useDebug } from "@/lib/debug-context";
import DebugToggle from "@/components/debug/DebugToggle";
import { useTour } from "@/components/TourProvider";

const navLinks = [
  { href: "/dashboard", label: "Dashboard", icon: HomeIcon },
  { href: "/orgs", label: "Organizations", icon: BuildingOfficeIcon },
  { href: "/playground", label: "Playground", icon: BeakerIcon },
];

export default function Navigation() {
  const pathname = usePathname();
  const { data: session } = useSession();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const { panelOpen, setPanelOpen } = useDebug();
  const { startTour } = useTour();

  return (
    <header className="sticky top-0 z-40 border-b border-[var(--color-border)] bg-[var(--color-bg)]">
      <nav className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8" aria-label="Main navigation">
        <div className="flex h-14 items-center justify-between">
          {/* Logo and main nav */}
          <div className="flex items-center gap-6">
            <Link href="/dashboard" className="flex items-center gap-2 font-bold text-lg">
              <CodeBracketIcon className="h-6 w-6 text-primary-600" />
              <span>Gitty</span>
            </Link>

            <div className="hidden md:flex items-center gap-1">
              {navLinks.map((link) => (
                <Link
                  key={link.href}
                  href={link.href}
                  className={cn(
                    "flex items-center gap-1.5 px-3 py-1.5 rounded-md text-sm font-medium transition-colors",
                    pathname.startsWith(link.href)
                      ? "bg-[var(--color-surface)] text-[var(--color-text)]"
                      : "text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-[var(--color-surface)]"
                  )}
                >
                  <link.icon className="h-4 w-4" />
                  {link.label}
                </Link>
              ))}
            </div>
          </div>

          {/* Right side */}
          <div className="flex items-center gap-3">
            <div data-tour="debug-panel">
              <DebugToggle active={panelOpen} onClick={() => setPanelOpen(!panelOpen)} />
            </div>

            <button
              className="p-1.5 rounded-md text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-[var(--color-surface)]"
              aria-label="Notifications"
            >
              <BellIcon className="h-5 w-5" />
            </button>

            {session?.user && (
              <Dropdown
                trigger={
                  <button className="flex items-center gap-2 rounded-full focus:outline-none focus:ring-2 focus:ring-primary-500 focus:ring-offset-2">
                    <Avatar
                      name={session.user.name || session.user.email || "User"}
                      src={session.user.image}
                      size="sm"
                    />
                  </button>
                }
                items={[
                  {
                    label: session.user.name || "Profile",
                    onClick: () => {},
                    icon: <FolderIcon className="h-4 w-4" />,
                  },
                  {
                    label: "Restart Tour",
                    onClick: () => startTour(),
                  },
                  {
                    label: "Sign out",
                    onClick: () => signOut({ callbackUrl: "/login" }),
                    danger: true,
                  },
                ]}
              />
            )}

            {/* Mobile menu button */}
            <button
              className="md:hidden p-1.5 rounded-md text-[var(--color-text-muted)] hover:text-[var(--color-text)]"
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              aria-label="Toggle menu"
            >
              {mobileMenuOpen ? (
                <XMarkIcon className="h-5 w-5" />
              ) : (
                <Bars3Icon className="h-5 w-5" />
              )}
            </button>
          </div>
        </div>

        {/* Mobile menu */}
        {mobileMenuOpen && (
          <div className="md:hidden border-t border-[var(--color-border)] py-2">
            {navLinks.map((link) => (
              <Link
                key={link.href}
                href={link.href}
                onClick={() => setMobileMenuOpen(false)}
                className={cn(
                  "flex items-center gap-2 px-3 py-2 rounded-md text-sm font-medium",
                  pathname.startsWith(link.href)
                    ? "bg-[var(--color-surface)] text-[var(--color-text)]"
                    : "text-[var(--color-text-muted)]"
                )}
              >
                <link.icon className="h-4 w-4" />
                {link.label}
              </Link>
            ))}
          </div>
        )}
      </nav>
    </header>
  );
}
