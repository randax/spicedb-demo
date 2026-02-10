"use client";

import Link from "next/link";
import { BuildingOfficeIcon } from "@heroicons/react/24/outline";
import type { OrganizationResponse } from "@/types/api";

interface OrganizationCardProps {
  organization: OrganizationResponse;
  repoCount?: number;
}

export default function OrganizationCard({ organization, repoCount = 0 }: OrganizationCardProps) {
  return (
    <Link
      href={`/orgs/${organization.id}`}
      className="card p-4 hover:border-primary-300 transition-colors group"
    >
      <div className="flex items-start gap-3">
        <div className="p-2 rounded-md bg-[var(--color-surface)] text-[var(--color-text-muted)] group-hover:text-primary-600">
          <BuildingOfficeIcon className="h-5 w-5" />
        </div>
        <div className="flex-1 min-w-0">
          <h3 className="text-sm font-semibold truncate group-hover:text-primary-600">
            {organization.displayName || organization.name}
          </h3>
          {organization.description && (
            <p className="text-xs text-[var(--color-text-muted)] mt-0.5 line-clamp-2">
              {organization.description}
            </p>
          )}
          <div className="flex items-center gap-3 mt-2 text-xs text-[var(--color-text-subtle)]">
            <span>{repoCount} repositories</span>
          </div>
        </div>
      </div>
    </Link>
  );
}
