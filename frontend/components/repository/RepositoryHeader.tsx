"use client";

import { useState } from "react";
import Link from "next/link";
import { BookOpenIcon, CheckIcon, ClipboardDocumentIcon, LockClosedIcon } from "@heroicons/react/24/outline";
import type { RepositoryResponse } from "@/types/api";
import Badge from "@/components/ui/Badge";
import Button from "@/components/ui/Button";

interface RepositoryHeaderProps {
  repository: RepositoryResponse;
}

export default function RepositoryHeader({ repository }: RepositoryHeaderProps) {
  const [copied, setCopied] = useState(false);
  const cloneUrl = `${process.env.NEXT_PUBLIC_GIT_URL || "http://localhost:8081"}/${repository.organizationName}/${repository.name}.git`;

  const copyCloneUrl = () => {
    navigator.clipboard.writeText(cloneUrl);
    setCopied(true);
    setTimeout(() => setCopied(false), 1600);
  };

  return (
    <div className="mb-4 border-b border-[var(--color-border)] pb-4">
      <div className="flex flex-col gap-3 lg:flex-row lg:items-start lg:justify-between">
        <div className="min-w-0">
          <div className="flex min-w-0 items-center gap-2 text-xl leading-8">
            <BookOpenIcon className="h-5 w-5 shrink-0 text-[var(--color-text-muted)]" />
            <Link
              href={`/orgs/${repository.organizationId}`}
              className="truncate text-[var(--color-accent)] hover:underline"
            >
              {repository.organizationName}
            </Link>
            <span className="text-[var(--color-text-muted)]">/</span>
            <h1 className="truncate text-xl font-semibold">{repository.name}</h1>
            <Badge variant={repository.visibility === "PUBLIC" ? "neutral" : "warning"}>
              {repository.visibility === "PUBLIC" ? "Public" : "Private"}
            </Badge>
          </div>
          {repository.description && (
            <p className="mt-1 text-sm text-[var(--color-text-muted)]">{repository.description}</p>
          )}
        </div>

        <div className="flex items-center gap-2 lg:shrink-0">
          <div className="flex min-w-0 items-center rounded-md border border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-2 py-1.5">
            {repository.visibility === "PRIVATE" ? (
              <LockClosedIcon className="mr-2 h-4 w-4 shrink-0 text-[var(--color-text-muted)]" />
            ) : null}
            <code className="max-w-[240px] truncate bg-transparent p-0 text-xs text-[var(--color-text-muted)]">
              {cloneUrl}
            </code>
          </div>
          <Button
            variant="default"
            size="sm"
            onClick={copyCloneUrl}
            aria-label="Copy clone URL"
            className="shrink-0"
          >
            {copied ? <CheckIcon className="h-4 w-4" /> : <ClipboardDocumentIcon className="h-4 w-4" />}
            {copied ? "Copied" : "Copy"}
          </Button>
        </div>
      </div>
    </div>
  );
}
