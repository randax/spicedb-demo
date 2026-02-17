"use client";

import type { FileTreeNode } from "@/types/api";
import { FolderIcon, DocumentIcon } from "@heroicons/react/24/outline";

interface FileTreeProps {
  files: FileTreeNode[];
  currentPath?: string;
  onFileClick: (node: FileTreeNode) => void;
}

export default function FileTree({ files, currentPath, onFileClick }: FileTreeProps) {
  const currentFiles = files.filter((file) => {
    if (!currentPath) {
      return !file.path.includes("/");
    }

    const relativePath = file.path.startsWith(`${currentPath}/`) ? file.path.slice(currentPath.length + 1) : null;
    return relativePath !== null && !relativePath.includes("/");
  });

  const sorted = [...currentFiles].sort((a, b) => {
    if (a.type !== b.type) {
      return a.type === "DIRECTORY" ? -1 : 1;
    }
    return a.name.localeCompare(b.name);
  });

  return (
    <div className="card overflow-hidden">
      <table className="w-full table-fixed text-sm">
        <thead className="bg-[var(--color-bg-subtle)] text-xs font-medium text-[var(--color-text-muted)]">
          <tr>
            <th className="w-[55%] px-4 py-2 text-left">Name</th>
            <th className="w-[30%] px-3 py-2 text-left hidden md:table-cell">Last commit</th>
            <th className="w-[15%] px-4 py-2 text-right hidden md:table-cell">Updated</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-[var(--color-border)]">
          {sorted.map((file) => (
            <tr key={file.path} className="hover:bg-[var(--color-bg-subtle)]">
              <td className="px-4 py-2.5">
                <button
                  type="button"
                  onClick={() => onFileClick(file)}
                  className="flex w-full items-center gap-2 text-left"
                >
                  {file.type === "DIRECTORY" ? (
                    <FolderIcon className="h-4 w-4 shrink-0 text-[var(--color-accent)]" />
                  ) : (
                    <DocumentIcon className="h-4 w-4 shrink-0 text-[var(--color-text-muted)]" />
                  )}
                  <span className={file.type === "DIRECTORY" ? "font-medium text-[var(--color-accent)]" : "text-[var(--color-text)]"}>
                    {file.name}
                  </span>
                </button>
              </td>
              <td className="hidden truncate px-3 py-2.5 text-[var(--color-text-muted)] md:table-cell">
                {file.lastCommitMessage || "-"}
              </td>
              <td className="hidden whitespace-nowrap px-4 py-2.5 text-right text-[var(--color-text-subtle)] md:table-cell">
                {file.lastCommitDate || "-"}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
