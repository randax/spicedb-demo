"use client";

import { useEffect, useState } from "react";
import { useApiClient } from "@/lib/use-api-client";
import type { FileContentResponse } from "@/types/api";
import LoadingSpinner from "@/components/ui/LoadingSpinner";

interface FileViewerProps {
  repositoryId: string;
  filePath: string;
  ref_: string;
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
    return <div className="card p-4 text-center text-sm text-[var(--color-danger)]">{error || "Failed to load file"}</div>;
  }

  const lines = content.content.split("\n");
  const fileName = filePath.split("/").pop() || filePath;

  return (
    <div className="card overflow-hidden">
      <div className="flex flex-col gap-2 border-b border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-4 py-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="min-w-0 text-sm">
          <p className="truncate font-medium text-[var(--color-text)]">{fileName}</p>
          <p className="truncate text-xs text-[var(--color-text-muted)]">{filePath}</p>
        </div>
        <span className="shrink-0 text-xs text-[var(--color-text-muted)]">
          {lines.length} lines • {content.size} bytes
        </span>
      </div>

      <div className="max-h-[70vh] overflow-auto">
        <pre className="text-[12px] leading-5">
          <code>
            {lines.map((line, index) => (
              <div key={`${index}-${line.length}`} className="group flex border-b border-transparent hover:bg-[var(--color-bg-subtle)]">
                <span className="inline-flex w-12 shrink-0 select-none justify-end border-r border-[var(--color-border)] bg-[var(--color-bg-subtle)] px-2 text-[11px] text-[var(--color-text-subtle)] group-hover:bg-[var(--color-bg-inset)]">
                  {index + 1}
                </span>
                <span className="whitespace-pre px-4 text-[var(--color-text)]">{line || " "}</span>
              </div>
            ))}
          </code>
        </pre>
      </div>
    </div>
  );
}
