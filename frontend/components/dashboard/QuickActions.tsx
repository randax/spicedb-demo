"use client";

import Link from "next/link";
import { useMemo } from "react";
import { useRouter } from "next/navigation";
import { PlusIcon } from "@heroicons/react/24/outline";
import { ChevronDownIcon } from "@heroicons/react/24/solid";
import Button from "@/components/ui/Button";
import Dropdown from "@/components/ui/Dropdown";
import type { OrganizationResponse } from "@/types/api";

interface QuickActionsProps {
  organizations: OrganizationResponse[];
}

export default function QuickActions({ organizations }: QuickActionsProps) {
  const router = useRouter();

  const sortedOrganizations = useMemo(
    () =>
      [...organizations].sort((a, b) => {
        const aName = (a.displayName || a.name).toLowerCase();
        const bName = (b.displayName || b.name).toLowerCase();
        return aName.localeCompare(bName);
      }),
    [organizations]
  );

  if (sortedOrganizations.length === 0) {
    return (
      <div className="flex items-center gap-2">
        <Button variant="primary" size="sm" disabled title="Create an organization first">
          <PlusIcon className="h-4 w-4" />
          New Repository
        </Button>
      </div>
    );
  }

  if (sortedOrganizations.length === 1) {
    const org = sortedOrganizations[0];
    return (
      <div className="flex items-center gap-2">
        <Link href={`/orgs/${org.id}/repos/new`}>
          <Button variant="primary" size="sm">
            <PlusIcon className="h-4 w-4" />
            New Repository
          </Button>
        </Link>
      </div>
    );
  }

  const items = sortedOrganizations.map((org) => ({
    label: org.displayName || org.name,
    onClick: () => router.push(`/orgs/${org.id}/repos/new`),
  }));

  return (
    <div className="flex items-center gap-2">
      <Dropdown
        align="right"
        trigger={
          <Button variant="primary" size="sm">
            <PlusIcon className="h-4 w-4" />
            New Repository
            <ChevronDownIcon className="h-3.5 w-3.5" />
          </Button>
        }
        items={items}
      />
    </div>
  );
}
