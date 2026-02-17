"use client";

import type { FileTreeNode } from "@/types/api";
import { FolderIcon, DocumentIcon } from "@heroicons/react/24/outline";

interface FileTreeProps {
  files: FileTreeNode[];
  currentPath?: string;
  onFileClick: (node: FileTreeNode) => void;
}

export default function FileTree({ files, currentPath, onFileClick }: FileTreeProps) {
  // Filter to current directory level
  const currentFiles = files.filter((f) => {
    if (!currentPath) {
      // Root level: show files with no directory separator
      return !f.path.includes("/");
    }
    // Show files directly inside currentPath
    const relativePath = f.path.startsWith(currentPath + "/")
      ? f.path.slice(currentPath.length + 1)
      : null;
    return relativePath !== null && !relativePath.includes("/");
  });

  // Sort: directories first, then alphabetical
  const sorted = [...currentFiles].sort((a, b) => {
    if (a.type !== b.type) return a.type === "DIRECTORY" ? -1 : 1;
    return a.name.localeCompare(b.name);
  });

  return (
    <div className="card overflow-hidden">
      <table className="w-full text-sm">
        <tbody className="divide-y divide-[var(--color-border)]">
          {sorted.map((file) => (
            <tr
              key={file.path}
              onClick={() => onFileClick(file)}
              className="hover:bg-[var(--color-surface)] cursor-pointer"
            >
              <td className="px-4 py-2 w-8">
                {file.type === "DIRECTORY" ? (
                  <FolderIcon className="h-4 w-4 text-primary-500" />
                ) : (
                  <DocumentIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
                )}
              </td>
              <td className="px-2 py-2">
                <span className={file.type === "DIRECTORY" ? "text-primary-600 font-medium" : ""}>
                  {file.name}
                </span>
              </td>
              <td className="px-2 py-2 text-[var(--color-text-muted)] truncate max-w-xs hidden md:table-cell">
                {file.lastCommitMessage}
              </td>
              <td className="px-4 py-2 text-[var(--color-text-subtle)] text-right whitespace-nowrap hidden md:table-cell">
                {file.lastCommitDate}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
