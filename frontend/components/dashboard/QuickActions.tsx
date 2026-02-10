"use client";

import Link from "next/link";
import { PlusIcon } from "@heroicons/react/24/outline";
import Button from "@/components/ui/Button";

export default function QuickActions() {
  return (
    <div className="flex items-center gap-2">
      <Link href="/orgs/new">
        <Button variant="primary" size="sm">
          <PlusIcon className="h-4 w-4" />
          New Organization
        </Button>
      </Link>
    </div>
  );
}
