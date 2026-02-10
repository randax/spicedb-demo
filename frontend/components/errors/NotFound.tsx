"use client";

import { MagnifyingGlassIcon } from "@heroicons/react/24/outline";
import Button from "@/components/ui/Button";
import { useRouter } from "next/navigation";

interface NotFoundProps {
  resource?: string;
}

export default function NotFound({ resource }: NotFoundProps) {
  const router = useRouter();

  return (
    <div className="flex flex-col items-center justify-center py-16 px-4 text-center">
      <MagnifyingGlassIcon className="h-16 w-16 text-[var(--color-text-muted)] mb-4" />
      <h2 className="text-xl font-semibold mb-2">
        {resource ? `${resource} Not Found` : "Page Not Found"}
      </h2>
      <p className="text-sm text-[var(--color-text-muted)] mb-6 max-w-md">
        The {resource?.toLowerCase() || "page"} you&apos;re looking for doesn&apos;t exist or you may not have access to it.
        Check that the URL is correct.
      </p>
      <div className="flex gap-2">
        <Button variant="secondary" onClick={() => router.back()}>
          Go Back
        </Button>
        <Button variant="primary" onClick={() => router.push("/dashboard")}>
          Go to Dashboard
        </Button>
      </div>
    </div>
  );
}
