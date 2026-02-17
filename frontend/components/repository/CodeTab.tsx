"use client";

import { useMemo, useState } from "react";
import type { RepositoryResponse, FileTreeNode, BranchResponse } from "@/types/api";
import FileTree from "./FileTree";
import FileViewer from "./FileViewer";
import Select from "@/components/ui/Select";
import EmptyState from "@/components/ui/EmptyState";
import { CodeBracketIcon, CodeBracketSquareIcon } from "@heroicons/react/24/outline";

interface CodeTabProps {
  repository: RepositoryResponse;
  files: FileTreeNode[];
  branches: BranchResponse[];
}

export default function CodeTab({ repository, files, branches }: CodeTabProps) {
  const [currentRef, setCurrentRef] = useState(repository.defaultBranch || "main");
  const [currentPath, setCurrentPath] = useState<string | null>(null);

  const breadcrumbs = useMemo(() => currentPath?.split("/").filter(Boolean) ?? [], [currentPath]);

  const handleFileClick = (node: FileTreeNode) => {
    setCurrentPath(node.path);
  };

  const handleBreadcrumbClick = (index: number) => {
    if (index < 0) {
      setCurrentPath(null);
      return;
    }

    const path = breadcrumbs.slice(0, index + 1).join("/");
    setCurrentPath(path);
  };

  if (files.length === 0) {
    return (
      <EmptyState
        icon={<CodeBracketIcon className="h-12 w-12" />}
        title="This repository is empty"
        description="Push some code to get started"
      />
    );
  }

  const selectedFile = currentPath ? files.find((f) => f.path === currentPath && f.type === "FILE") : null;

  return (
    <div className="space-y-4">
      <div className="card border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-4 py-3">
        <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex items-center gap-3">
            <div className="relative">
              <CodeBracketSquareIcon className="pointer-events-none absolute left-2 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--color-text-muted)]" />
              <Select
                value={currentRef}
                onChange={(e) => setCurrentRef(e.target.value)}
                className="w-56 pl-8"
                aria-label="Select branch"
              >
                {branches.map((branch) => (
                  <option key={branch.name} value={branch.name}>
                    {branch.name}
                    {branch.isDefault ? " (default)" : ""}
                  </option>
                ))}
              </Select>
            </div>
            <span className="text-xs text-[var(--color-text-muted)]">{files.length} files</span>
          </div>

          <nav className="flex flex-wrap items-center gap-1 text-sm" aria-label="Path">
            <button
              type="button"
              onClick={() => handleBreadcrumbClick(-1)}
              className="rounded px-1 text-[var(--color-accent)] hover:underline"
            >
              {repository.name}
            </button>
            {breadcrumbs.map((crumb, index) => (
              <span key={`${crumb}-${index}`} className="flex items-center gap-1">
                <span className="text-[var(--color-text-subtle)]">/</span>
                <button
                  type="button"
                  onClick={() => handleBreadcrumbClick(index)}
                  className={
                    index === breadcrumbs.length - 1
                      ? "rounded px-1 font-medium text-[var(--color-text)]"
                      : "rounded px-1 text-[var(--color-accent)] hover:underline"
                  }
                >
                  {crumb}
                </button>
              </span>
            ))}
          </nav>
        </div>
      </div>

      {selectedFile ? (
        <FileViewer repositoryId={repository.id} filePath={selectedFile.path} ref_={currentRef} />
      ) : (
        <FileTree files={files} currentPath={currentPath || undefined} onFileClick={handleFileClick} />
      )}
    </div>
  );
}
