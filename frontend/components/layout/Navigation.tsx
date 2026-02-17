"use client";

import { useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { signOut, useSession } from "next-auth/react";
import {
  Bars3Icon,
  XMarkIcon,
  HomeIcon,
  BuildingOffice2Icon,
  BeakerIcon,
  BellIcon,
  CommandLineIcon,
  ChevronDownIcon,
} from "@heroicons/react/24/outline";
import { CodeBracketIcon } from "@heroicons/react/24/solid";
import { cn } from "@/lib/styles";
import Avatar from "@/components/ui/Avatar";
import Dropdown from "@/components/ui/Dropdown";
import { useDebug } from "@/lib/debug-context";
import DebugToggle from "@/components/debug/DebugToggle";
import { useTour } from "@/components/TourProvider";

const navLinks = [
  { href: "/dashboard", label: "Dashboard", icon: HomeIcon },
  { href: "/orgs", label: "Organizations", icon: BuildingOffice2Icon },
  { href: "/playground", label: "Playground", icon: BeakerIcon },
];

export default function Navigation() {
  const pathname = usePathname();
  const { data: session } = useSession();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const { panelOpen, setPanelOpen } = useDebug();
  const { startTour } = useTour();

  return (
    <header className="sticky top-0 z-40 border-b border-[var(--color-border)] bg-[var(--color-bg-subtle)]">
      <nav className="mx-auto max-w-[1280px] px-4 sm:px-6 lg:px-8" aria-label="Main navigation">
        <div className="flex h-14 items-center justify-between gap-3">
          <div className="flex min-w-0 items-center gap-3">
            <Link href="/dashboard" className="flex items-center gap-2 text-[var(--color-text)] no-underline">
              <CodeBracketIcon className="h-7 w-7" />
              <span className="text-base font-semibold">Gitty</span>
            </Link>

            <div className="hidden md:flex md:items-center md:gap-2">
              <label className="relative block">
                <CommandLineIcon className="pointer-events-none absolute left-2 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--color-text-subtle)]" />
                <input
                  type="search"
                  aria-label="Search"
                  placeholder="Type / to search"
                  className="h-8 w-56 rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] pl-8 pr-3 text-sm text-[var(--color-text)] placeholder:text-[var(--color-text-subtle)]"
                />
              </label>

              {navLinks.map((link) => (
                <Link
                  key={link.href}
                  href={link.href}
                  className={cn(
                    "inline-flex h-8 items-center rounded-md px-2.5 text-sm font-medium no-underline",
                    pathname.startsWith(link.href)
                      ? "bg-[var(--color-bg)] text-[var(--color-text)]"
                      : "text-[var(--color-text-muted)] hover:bg-[var(--color-bg)] hover:text-[var(--color-text)]"
                  )}
                >
                  {link.label}
                </Link>
              ))}
            </div>
          </div>

          <div className="flex items-center gap-2">
            <div data-tour="debug-panel">
              <DebugToggle active={panelOpen} onClick={() => setPanelOpen(!panelOpen)} />
            </div>

            <button
              type="button"
              className="inline-flex h-8 w-8 items-center justify-center rounded-md text-[var(--color-text-muted)] hover:bg-[var(--color-bg)] hover:text-[var(--color-text)]"
              aria-label="Notifications"
            >
              <BellIcon className="h-5 w-5" />
            </button>

            {session?.user && (
              <Dropdown
                trigger={
                  <button
                    type="button"
                    className="inline-flex h-8 items-center gap-1 rounded-md border border-transparent px-1.5 text-sm hover:border-[var(--color-border)]"
                  >
                    <Avatar
                      name={session.user.name || session.user.email || "User"}
                      src={session.user.image}
                      size="sm"
                    />
                    <ChevronDownIcon className="h-3.5 w-3.5 text-[var(--color-text-muted)]" />
                  </button>
                }
                items={[
                  {
                    label: session.user.name || "Profile",
                    onClick: () => {},
                  },
                  {
                    label: "Restart tour",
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

            <button
              type="button"
              className="inline-flex h-8 w-8 items-center justify-center rounded-md text-[var(--color-text-muted)] hover:bg-[var(--color-bg)] hover:text-[var(--color-text)] md:hidden"
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              aria-label="Toggle menu"
            >
              {mobileMenuOpen ? <XMarkIcon className="h-5 w-5" /> : <Bars3Icon className="h-5 w-5" />}
            </button>
          </div>
        </div>

        {mobileMenuOpen && (
          <div className="border-t border-[var(--color-border)] py-2 md:hidden">
            {navLinks.map((link) => (
              <Link
                key={link.href}
                href={link.href}
                onClick={() => setMobileMenuOpen(false)}
                className={cn(
                  "flex items-center gap-2 rounded-md px-3 py-2 text-sm font-medium no-underline",
                  pathname.startsWith(link.href)
                    ? "bg-[var(--color-bg)] text-[var(--color-text)]"
                    : "text-[var(--color-text-muted)] hover:bg-[var(--color-bg)] hover:text-[var(--color-text)]"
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
