"use client";

import { useState, useCallback, useMemo } from "react";
import toast from "react-hot-toast";
import { exportWorkspace, importWorkspace } from "@/lib/playground-api";
import type { ImportResult } from "@/lib/playground-api";
import {
  ArrowDownTrayIcon,
  ArrowUpTrayIcon,
  DocumentTextIcon,
  ExclamationTriangleIcon,
} from "@heroicons/react/24/outline";

export default function ImportExportTab() {
  const [exportContent, setExportContent] = useState<string | null>(null);
  const [importContent, setImportContent] = useState("");
  const [isExporting, setIsExporting] = useState(false);
  const [isImporting, setIsImporting] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);
  const [importResult, setImportResult] = useState<ImportResult | null>(null);

  const previewCounts = useMemo(() => {
    if (!importContent.trim()) return null;
    const lines = importContent.split("\n");
    let hasSchema = false;
    let relCount = 0;
    let assertCount = 0;
    let inRelationships = false;
    let inAssertions = false;

    for (const line of lines) {
      const trimmed = line.trim();
      if (trimmed.startsWith("schema:")) {
        hasSchema = true;
        inRelationships = false;
        inAssertions = false;
      }
      if (trimmed === "relationships:") {
        inRelationships = true;
        inAssertions = false;
      }
      if (trimmed === "assertions:") {
        inAssertions = true;
        inRelationships = false;
      }
      if (inRelationships && trimmed.startsWith("- resource:")) relCount++;
      if (inAssertions && trimmed.startsWith("- subject:")) assertCount++;
    }

    return { schema: hasSchema ? 1 : 0, relationships: relCount, assertions: assertCount };
  }, [importContent]);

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

  const handleImport = useCallback(async () => {
    if (!importContent.trim()) return;
    setShowConfirm(false);
    setIsImporting(true);
    setImportResult(null);
    try {
      const result = await importWorkspace(importContent);
      setImportResult(result);
      if (result.errors && result.errors.length > 0) {
        toast.error(`Import completed with ${result.errors.length} error(s)`);
      } else {
        toast.success("Workspace imported successfully");
        setImportContent("");
      }
    } catch (err) {
      toast.error("Import failed: " + (err instanceof Error ? err.message : "Unknown error"));
    } finally {
      setIsImporting(false);
    }
  }, [importContent]);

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
          <div className="mt-3 flex items-center gap-2">
            <button
              onClick={() => setShowConfirm(true)}
              disabled={isImporting}
              className="flex items-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 disabled:opacity-50"
            >
              {isImporting ? (
                <span className="animate-spin h-4 w-4 border-2 border-white border-t-transparent rounded-full" />
              ) : (
                <ArrowUpTrayIcon className="h-4 w-4" />
              )}
              Import
            </button>
            <button
              onClick={() => setImportContent("")}
              className="px-3 py-1.5 text-sm rounded-md border border-[var(--color-border)] hover:bg-[var(--color-surface)]"
            >
              Clear
            </button>
          </div>
        )}

        {/* Confirmation Dialog */}
        {showConfirm && (
          <div className="mt-3 p-3 rounded-md border border-[var(--badge-warning-border)] bg-[var(--badge-warning-bg)]">
            <div className="flex items-start gap-2">
              <ExclamationTriangleIcon className="h-5 w-5 text-[var(--color-warning)] flex-shrink-0 mt-0.5" />
              <div>
                <p className="text-sm font-medium text-[var(--color-warning)]">
                  Are you sure you want to import?
                </p>
                <p className="text-xs text-[var(--color-warning)] mt-1">
                  This will apply {previewCounts?.schema || 0} schema, create{" "}
                  {previewCounts?.relationships || 0} relationships, and{" "}
                  {previewCounts?.assertions || 0} assertions.
                  This may modify your current workspace.
                </p>
                <div className="flex items-center gap-2 mt-2">
                  <button
                    onClick={handleImport}
                    className="px-3 py-1 text-sm font-medium rounded-md bg-warning-600 text-white hover:bg-warning-700"
                  >
                    Confirm Import
                  </button>
                  <button
                    onClick={() => setShowConfirm(false)}
                    className="px-3 py-1 text-sm rounded-md border border-[var(--badge-warning-border)] text-[var(--color-warning)] hover:bg-[var(--badge-warning-bg)]"
                  >
                    Cancel
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}

        {/* Import Results */}
        {importResult && (
          <div className="mt-3 p-3 rounded-md border border-[var(--color-border)] bg-[var(--color-surface)]">
            <h3 className="text-sm font-medium mb-2">Import Results</h3>
            <div className="space-y-1 text-xs">
              <p>Schema applied: {importResult.schemaApplied ? "Yes" : "No"}</p>
              <p>Relationships created: {importResult.relationshipsCreated}</p>
              <p>Assertions created: {importResult.assertionsCreated}</p>
            </div>
            {importResult.errors && importResult.errors.length > 0 && (
              <div className="mt-2">
                <p className="text-xs font-medium text-[var(--color-danger)]">Errors:</p>
                <ul className="text-xs text-[var(--color-danger)] list-disc list-inside mt-1">
                  {importResult.errors.map((error, i) => (
                    <li key={i}>{error}</li>
                  ))}
                </ul>
              </div>
            )}
          </div>
        )}
      </section>
    </div>
  );
}
