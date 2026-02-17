"use client";

import { useState } from "react";
import type { RepositoryResponse, FileTreeNode, BranchResponse } from "@/types/api";
import FileTree from "./FileTree";
import FileViewer from "./FileViewer";
import Select from "@/components/ui/Select";
import EmptyState from "@/components/ui/EmptyState";
import { CodeBracketIcon } from "@heroicons/react/24/outline";

interface CodeTabProps {
  repository: RepositoryResponse;
  files: FileTreeNode[];
  branches: BranchResponse[];
}

export default function CodeTab({ repository, files, branches }: CodeTabProps) {
  const [currentRef, setCurrentRef] = useState(repository.defaultBranch || "main");
  const [currentPath, setCurrentPath] = useState<string | null>(null);
  const [breadcrumbs, setBreadcrumbs] = useState<string[]>([]);

  const handleFileClick = (node: FileTreeNode) => {
    if (node.type === "DIRECTORY") {
      setCurrentPath(node.path);
      setBreadcrumbs(node.path.split("/").filter(Boolean));
    } else {
      setCurrentPath(node.path);
      setBreadcrumbs(node.path.split("/").filter(Boolean));
    }
  };

  const handleBreadcrumbClick = (index: number) => {
    if (index < 0) {
      setCurrentPath(null);
      setBreadcrumbs([]);
    } else {
      const path = breadcrumbs.slice(0, index + 1).join("/");
      setCurrentPath(path);
      setBreadcrumbs(breadcrumbs.slice(0, index + 1));
    }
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

  return (
    <div>
      {/* Branch selector and breadcrumbs */}
      <div className="flex items-center gap-3 mb-4">
        <Select
          value={currentRef}
          onChange={(e) => setCurrentRef(e.target.value)}
          className="w-48"
        >
          {branches.map((branch) => (
            <option key={branch.name} value={branch.name}>
              {branch.name}
            </option>
          ))}
        </Select>

        {breadcrumbs.length > 0 && (
          <nav className="flex items-center gap-1 text-sm" aria-label="Breadcrumb">
            <button
              onClick={() => handleBreadcrumbClick(-1)}
              className="text-primary-600 hover:underline"
            >
              {repository.name}
            </button>
            {breadcrumbs.map((crumb, index) => (
              <span key={index} className="flex items-center gap-1">
                <span className="text-[var(--color-text-muted)]">/</span>
                <button
                  onClick={() => handleBreadcrumbClick(index)}
                  className={
                    index === breadcrumbs.length - 1
                      ? "font-medium"
                      : "text-primary-600 hover:underline"
                  }
                >
                  {crumb}
                </button>
              </span>
            ))}
          </nav>
        )}
      </div>

      {/* File tree or file viewer */}
      {currentPath && files.find((f) => f.path === currentPath && f.type === "FILE") ? (
        <FileViewer repositoryId={repository.id} filePath={currentPath} ref_={currentRef} />
      ) : (
        <FileTree
          files={files}
          currentPath={currentPath || undefined}
          onFileClick={handleFileClick}
        />
      )}
    </div>
  );
}
