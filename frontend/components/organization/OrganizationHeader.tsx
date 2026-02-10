"use client";

import { BuildingOfficeIcon, UserGroupIcon } from "@heroicons/react/24/outline";
import type { OrganizationResponse } from "@/types/api";

interface OrganizationHeaderProps {
  organization: OrganizationResponse;
  memberCount: number;
}

export default function OrganizationHeader({ organization, memberCount }: OrganizationHeaderProps) {
  return (
    <div className="mb-6">
      <div className="flex items-start gap-4">
        <div className="p-3 rounded-lg bg-[var(--color-surface)]">
          <BuildingOfficeIcon className="h-8 w-8 text-[var(--color-text-muted)]" />
        </div>
        <div className="flex-1">
          <h1 className="text-2xl font-bold">
            {organization.displayName || organization.name}
          </h1>
          {organization.displayName && (
            <p className="text-sm text-[var(--color-text-muted)]">{organization.name}</p>
          )}
          {organization.description && (
            <p className="text-sm text-[var(--color-text-muted)] mt-1">{organization.description}</p>
          )}
          <div className="flex items-center gap-4 mt-2 text-xs text-[var(--color-text-subtle)]">
            <span className="flex items-center gap-1">
              <UserGroupIcon className="h-3.5 w-3.5" />
              {memberCount} members
            </span>
          </div>
        </div>
      </div>
    </div>
  );
}
