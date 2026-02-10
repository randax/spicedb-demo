"use client";

import { useState } from "react";
import Link from "next/link";
import { FolderIcon, ClipboardIcon, CheckIcon } from "@heroicons/react/24/outline";
import type { RepositoryResponse } from "@/types/api";
import Badge from "@/components/ui/Badge";

interface RepositoryHeaderProps {
  repository: RepositoryResponse;
}

export default function RepositoryHeader({ repository }: RepositoryHeaderProps) {
  const [copied, setCopied] = useState(false);
  const cloneUrl = `${process.env.NEXT_PUBLIC_GIT_URL || "http://localhost:8081"}/${repository.organizationName}/${repository.name}.git`;

  const copyCloneUrl = () => {
    navigator.clipboard.writeText(cloneUrl);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  return (
    <div className="mb-6">
      <div className="flex items-start justify-between">
        <div className="flex items-center gap-3">
          <FolderIcon className="h-6 w-6 text-[var(--color-text-muted)]" />
          <div>
            <div className="flex items-center gap-2">
              <Link
                href={`/orgs/${repository.organizationId}`}
                className="text-lg text-primary-600 hover:underline"
              >
                {repository.organizationName}
              </Link>
              <span className="text-lg text-[var(--color-text-muted)]">/</span>
              <h1 className="text-lg font-bold">{repository.name}</h1>
              <Badge variant={repository.visibility === "PUBLIC" ? "success" : "warning"}>
                {repository.visibility.toLowerCase()}
              </Badge>
            </div>
            {repository.description && (
              <p className="text-sm text-[var(--color-text-muted)] mt-1">{repository.description}</p>
            )}
          </div>
        </div>

        {/* Clone URL */}
        <div className="flex items-center gap-1 bg-[var(--color-surface)] border border-[var(--color-border)] rounded-md px-3 py-1.5">
          <code className="text-xs text-[var(--color-text-muted)] max-w-[200px] truncate">{cloneUrl}</code>
          <button
            onClick={copyCloneUrl}
            className="p-1 rounded hover:bg-neutral-200"
            aria-label="Copy clone URL"
          >
            {copied ? (
              <CheckIcon className="h-4 w-4 text-success-600" />
            ) : (
              <ClipboardIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
            )}
          </button>
        </div>
      </div>
    </div>
  );
}
