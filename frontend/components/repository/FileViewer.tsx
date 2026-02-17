"use client";

import { useEffect, useState } from "react";
import dynamic from "next/dynamic";
import { useApiClient } from "@/lib/use-api-client";
import type { FileContentResponse } from "@/types/api";
import LoadingSpinner from "@/components/ui/LoadingSpinner";

const SyntaxHighlighter = dynamic(
  () => import("react-syntax-highlighter").then((mod) => mod.Light),
  { ssr: false }
);

interface FileViewerProps {
  repositoryId: string;
  filePath: string;
  ref_: string;
}

function getLanguage(path: string): string {
  const ext = path.split(".").pop()?.toLowerCase();
  const langMap: Record<string, string> = {
    ts: "typescript",
    tsx: "typescript",
    js: "javascript",
    jsx: "javascript",
    py: "python",
    rb: "ruby",
    java: "java",
    go: "go",
    rs: "rust",
    md: "markdown",
    json: "json",
    yaml: "yaml",
    yml: "yaml",
    xml: "xml",
    html: "html",
    css: "css",
    scss: "scss",
    sql: "sql",
    sh: "bash",
    bash: "bash",
    dockerfile: "dockerfile",
    toml: "toml",
  };
  return langMap[ext || ""] || "text";
}

export default function FileViewer({ repositoryId, filePath, ref_ }: FileViewerProps) {
  const api = useApiClient();
  const [content, setContent] = useState<FileContentResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoading(true);
    setError(null);
    api
      .get<FileContentResponse>(`/repositories/${repositoryId}/files/${filePath}?ref=${ref_}`)
      .then((res) => setContent(res.data))
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, [repositoryId, filePath, ref_, api]);

  if (loading) {
    return (
      <div className="card flex items-center justify-center py-12">
        <LoadingSpinner />
      </div>
    );
  }

  if (error || !content) {
    return (
      <div className="card p-4 text-center text-sm text-danger-600">
        {error || "Failed to load file"}
      </div>
    );
  }

  const language = getLanguage(filePath);
  const lines = content.content.split("\n");

  return (
    <div className="card overflow-hidden">
      <div className="flex items-center justify-between px-4 py-2 bg-[var(--color-surface)] border-b border-[var(--color-border)]">
        <span className="text-sm font-medium">{filePath.split("/").pop()}</span>
        <span className="text-xs text-[var(--color-text-muted)]">
          {lines.length} lines | {content.size} bytes
        </span>
      </div>
      <div className="overflow-x-auto">
        <pre className="text-sm leading-relaxed">
          <code>
            {lines.map((line, i) => (
              <div key={i} className="flex hover:bg-[var(--color-surface)]">
                <span className="inline-block w-12 px-2 text-right text-[var(--color-text-subtle)] select-none shrink-0 border-r border-[var(--color-border)]">
                  {i + 1}
                </span>
                <span className="px-4 whitespace-pre">{line}</span>
              </div>
            ))}
          </code>
        </pre>
      </div>
    </div>
  );
}
