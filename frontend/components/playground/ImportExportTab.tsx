"use client";

import { useState, useCallback } from "react";
import toast from "react-hot-toast";
import { exportWorkspace } from "@/lib/playground-api";
import {
  ArrowDownTrayIcon,
  ArrowUpTrayIcon,
  DocumentTextIcon,
} from "@heroicons/react/24/outline";

export default function ImportExportTab() {
  const [exportContent, setExportContent] = useState<string | null>(null);
  const [importContent, setImportContent] = useState("");
  const [isExporting, setIsExporting] = useState(false);

  const handleExport = useCallback(async () => {
    setIsExporting(true);
    try {
      const yaml = await exportWorkspace();
      setExportContent(yaml);
      toast.success("Workspace exported");
    } catch (err) {
      toast.error("Export failed: " + (err instanceof Error ? err.message : "Unknown error"));
    } finally {
      setIsExporting(false);
    }
  }, []);

  const handleDownload = useCallback(() => {
    if (!exportContent) return;
    const blob = new Blob([exportContent], { type: "text/yaml" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "workspace.yaml";
    a.click();
    URL.revokeObjectURL(url);
  }, [exportContent]);

  const handleFileUpload = useCallback((e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (event) => {
      setImportContent(event.target?.result as string);
    };
    reader.readAsText(file);
  }, []);

  return (
    <div className="p-4 space-y-6 max-w-3xl mx-auto">
      {/* Export Section */}
      <section>
        <h2 className="text-sm font-semibold mb-3 flex items-center gap-2">
          <ArrowDownTrayIcon className="h-4 w-4" />
          Export Workspace
        </h2>
        <p className="text-xs text-[var(--color-text-muted)] mb-3">
          Export the current schema, relationships, and assertions as a YAML file.
        </p>
        <div className="flex items-center gap-2 mb-3">
          <button
            onClick={handleExport}
            disabled={isExporting}
            className="flex items-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 disabled:opacity-50"
          >
            {isExporting ? (
              <span className="animate-spin h-4 w-4 border-2 border-white border-t-transparent rounded-full" />
            ) : (
              <DocumentTextIcon className="h-4 w-4" />
            )}
            Generate Export
          </button>
          {exportContent && (
            <button
              onClick={handleDownload}
              className="flex items-center gap-1.5 px-3 py-1.5 text-sm rounded-md border border-[var(--color-border)] hover:bg-[var(--color-surface)]"
            >
              <ArrowDownTrayIcon className="h-4 w-4" />
              Download YAML
            </button>
          )}
        </div>
        {exportContent && (
          <pre className="text-xs bg-[var(--color-surface)] border border-[var(--color-border)] rounded-md p-3 overflow-auto max-h-64 font-mono">
            {exportContent}
          </pre>
        )}
      </section>

      {/* Import Section */}
      <section>
        <h2 className="text-sm font-semibold mb-3 flex items-center gap-2">
          <ArrowUpTrayIcon className="h-4 w-4" />
          Import Workspace
        </h2>
        <p className="text-xs text-[var(--color-text-muted)] mb-3">
          Import a YAML workspace file. Upload a file or paste YAML content below.
        </p>

        <div className="mb-3">
          <label className="flex items-center gap-2 px-3 py-2 text-sm rounded-md border border-dashed border-[var(--color-border)] hover:bg-[var(--color-surface)] cursor-pointer transition-colors">
            <ArrowUpTrayIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
            <span className="text-[var(--color-text-muted)]">Choose a YAML file...</span>
            <input
              type="file"
              accept=".yaml,.yml"
              onChange={handleFileUpload}
              className="hidden"
            />
          </label>
        </div>

        <textarea
          value={importContent}
          onChange={(e) => setImportContent(e.target.value)}
          placeholder="Paste YAML content here..."
          rows={8}
          className="w-full text-xs font-mono rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-3 py-2 resize-none"
        />

        {importContent && (
          <div className="mt-3">
            <p className="text-xs text-[var(--color-text-muted)] mb-2">
              To import, use the individual playground features (Schema, Relationships, Assertions)
              to apply the relevant parts of the YAML content.
            </p>
          </div>
        )}
      </section>
    </div>
  );
}
