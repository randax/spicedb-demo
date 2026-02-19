"use client";

import { useState, useEffect, useCallback, useRef } from "react";
import dynamic from "next/dynamic";
import useSWR, { mutate as globalMutate } from "swr";
import toast from "react-hot-toast";
import { cn } from "@/lib/styles";
import { swrFetcher } from "@/lib/api-client";
import { applySchema, validateSchema, saveVersion } from "@/lib/playground-api";
import { calculateDiff } from "@/lib/diff-utils";
import { registerSpiceDbLanguage, type Monaco } from "@/lib/spicedb-intellisense";
import {
  PLAYGROUND_SCHEMA_ROLLBACK_EVENT,
  type PlaygroundSchemaRollbackEventDetail,
} from "@/lib/playground-events";
import SchemaToolbar from "./SchemaToolbar";
import SaveVersionModal from "./SaveVersionModal";
import ApplyConfirmDialog from "./ApplyConfirmDialog";
import type { SchemaResponse, SchemaValidationResponse } from "@/types/playground";

const MonacoEditor = dynamic(() => import("@monaco-editor/react"), { ssr: false });

export default function SchemaEditor() {
  const { data: schemaData, mutate } = useSWR<SchemaResponse>(
    "/playground/schema",
    swrFetcher
  );

  const [editorContent, setEditorContent] = useState("");
  const [validationResult, setValidationResult] = useState<SchemaValidationResponse | null>(null);
  const [isApplying, setIsApplying] = useState(false);
  const [isValidating, setIsValidating] = useState(false);
  const [showSaveModal, setShowSaveModal] = useState(false);
  const [showDiff, setShowDiff] = useState(false);
  const [showApplyConfirm, setShowApplyConfirm] = useState(false);
  const editorRef = useRef<unknown>(null);
  const lastLoadedSchemaRef = useRef<string | null>(null);

  useEffect(() => {
    const incomingSchema = schemaData?.schemaContent;
    if (!incomingSchema) {
      return;
    }

    setEditorContent((currentEditor) => {
      const previousLoadedSchema = lastLoadedSchemaRef.current;

      // Initial load: hydrate editor from backend schema.
      if (previousLoadedSchema === null) {
        lastLoadedSchemaRef.current = incomingSchema;
        return currentEditor || incomingSchema;
      }

      const editorMatchesLastLoadedSchema = currentEditor === previousLoadedSchema;
      lastLoadedSchemaRef.current = incomingSchema;

      // Only auto-sync when the editor has no unsaved local edits.
      if (editorMatchesLastLoadedSchema) {
        return incomingSchema;
      }

      return currentEditor;
    });
  }, [schemaData?.schemaContent]);

  useEffect(() => {
    const handleSchemaRollback = (event: Event) => {
      const customEvent = event as CustomEvent<PlaygroundSchemaRollbackEventDetail>;
      const rolledBackSchema = customEvent.detail?.schemaContent;
      if (!rolledBackSchema) {
        return;
      }

      // Rollback is an explicit user action: always sync editor to rolled-back schema.
      lastLoadedSchemaRef.current = rolledBackSchema;
      setEditorContent(rolledBackSchema);
      setValidationResult(null);
      localStorage.removeItem("playground-schema-draft");
    };

    window.addEventListener(PLAYGROUND_SCHEMA_ROLLBACK_EVENT, handleSchemaRollback);
    return () => {
      window.removeEventListener(PLAYGROUND_SCHEMA_ROLLBACK_EVENT, handleSchemaRollback);
    };
  }, []);

  // Auto-save draft to localStorage
  useEffect(() => {
    const timer = setInterval(() => {
      if (editorContent) {
        localStorage.setItem("playground-schema-draft", editorContent);
      }
    }, 5000);
    return () => clearInterval(timer);
  }, [editorContent]);

  const handleValidate = useCallback(async () => {
    setIsValidating(true);
    try {
      const result = await validateSchema(editorContent);
      setValidationResult(result);
      if (result.valid) {
        toast.success("Schema is valid");
      } else {
        toast.error(`Schema has ${result.errors.length} error(s)`);
      }
    } catch (err) {
      toast.error("Validation failed: " + (err instanceof Error ? err.message : "Unknown error"));
    } finally {
      setIsValidating(false);
    }
  }, [editorContent]);

  const handleApplyClick = useCallback(async () => {
    // First validate, then show confirmation dialog
    setIsValidating(true);
    try {
      const result = await validateSchema(editorContent);
      setValidationResult(result);
      if (!result.valid) {
        toast.error(`Schema has ${result.errors.length} error(s) - fix before applying`);
        return;
      }
      setShowApplyConfirm(true);
    } catch (err) {
      toast.error("Validation failed: " + (err instanceof Error ? err.message : "Unknown error"));
    } finally {
      setIsValidating(false);
    }
  }, [editorContent]);

  const handleApplyConfirm = useCallback(async () => {
    setIsApplying(true);
    try {
      await applySchema(editorContent);
      await mutate();
      await globalMutate('/playground/schema/versions');
      setValidationResult(null);
      setShowApplyConfirm(false);
      toast.success("Schema applied successfully");
    } catch (err) {
      toast.error("Failed to apply schema: " + (err instanceof Error ? err.message : "Unknown error"));
    } finally {
      setIsApplying(false);
    }
  }, [editorContent, mutate]);

  const handleSaveVersion = useCallback(
    async (name: string, description?: string) => {
      try {
        const hasUnsavedChanges = schemaData?.schemaContent !== editorContent;

        if (hasUnsavedChanges) {
          // Save Version from editor should persist the edited schema, not only current backend schema.
          const validation = await validateSchema(editorContent);
          setValidationResult(validation);
          if (!validation.valid) {
            toast.error(`Schema has ${validation.errors.length} error(s) - fix before saving version`);
            return;
          }

          await applySchema(editorContent, { name, description });
          await mutate();
          await globalMutate('/playground/schema/versions');
          localStorage.removeItem("playground-schema-draft");
          toast.success("Schema applied and version saved");
          setShowSaveModal(false);
          return;
        }

        await saveVersion({ name, description });
        await globalMutate('/playground/schema/versions');
        toast.success("Version saved");
        setShowSaveModal(false);
      } catch (err) {
        toast.error("Failed to save version: " + (err instanceof Error ? err.message : "Unknown error"));
      }
    },
    [schemaData?.schemaContent, editorContent, mutate]
  );

  const handleEditorMount = useCallback((editor: unknown, monaco: unknown) => {
    editorRef.current = editor;
    registerSpiceDbLanguage(monaco as Monaco);
  }, []);

  const hasChanges = schemaData?.schemaContent !== editorContent;
  const hasValidationErrors = validationResult !== null && !validationResult.valid;

  return (
    <div className="flex flex-col h-full">
      <SchemaToolbar
        onApply={handleApplyClick}
        onValidate={handleValidate}
        onSaveVersion={() => setShowSaveModal(true)}
        onShowDiff={() => setShowDiff(!showDiff)}
        isApplying={isApplying}
        isValidating={isValidating}
        hasChanges={hasChanges}
        hasValidationErrors={hasValidationErrors}
        currentVersion={schemaData?.currentVersion || "unknown"}
      />

      <div className="flex-1 relative">
        {showDiff && schemaData?.schemaContent ? (
          <div className="h-full overflow-auto p-4 font-mono text-xs">
            <div className="mb-2 text-sm font-semibold text-[var(--color-text-muted)]">
              Diff (current vs. editor)
            </div>
            {(() => {
              const diffLines = calculateDiff(schemaData.schemaContent, editorContent);
              return diffLines.map((line, i) => (
                <div
                  key={i}
                  className={cn(
                    "px-2 py-0.5",
                    line.type === "added" && "bg-[var(--badge-success-bg)] text-[var(--color-success)]",
                    line.type === "removed" && "bg-[var(--badge-danger-bg)] text-[var(--color-danger)]",
                    line.type === "unchanged" && "text-[var(--color-text-muted)]"
                  )}
                >
                  <span className="select-none mr-2 opacity-50">
                    {line.type === "added" ? "+" : line.type === "removed" ? "-" : " "}
                  </span>
                  {line.text || "\u00A0"}
                </div>
              ));
            })()}
          </div>
        ) : (
          <MonacoEditor
            height="100%"
            defaultLanguage="spicedb"
            theme="vs-dark"
            value={editorContent}
            onChange={(value) => setEditorContent(value || "")}
            onMount={handleEditorMount}
            options={{
              minimap: { enabled: true },
              lineNumbers: "on",
              fontSize: 13,
              fontFamily: "'JetBrains Mono', 'Fira Code', monospace",
              scrollBeyondLastLine: false,
              automaticLayout: true,
              tabSize: 4,
              wordWrap: "off",
              folding: true,
              quickSuggestions: true,
              suggestOnTriggerCharacters: true,
              acceptSuggestionOnEnter: "on",
              tabCompletion: "on",
            }}
          />
        )}
      </div>

      {/* Validation Errors Panel */}
      {validationResult && !validationResult.valid && (
        <div className="border-t border-[var(--badge-danger-border)] bg-[var(--badge-danger-bg)] px-4 py-2 max-h-32 overflow-auto">
          <h4 className="text-xs font-semibold text-[var(--color-danger)] mb-1">
            Validation Errors ({validationResult.errors.length})
          </h4>
          {validationResult.errors.map((error, i) => (
            <div key={i} className="text-xs text-[var(--color-danger)] py-0.5">
              {error.line && <span className="font-mono mr-2">Line {error.line}:</span>}
              {error.message}
            </div>
          ))}
        </div>
      )}

      {showSaveModal && (
        <SaveVersionModal
          onSave={handleSaveVersion}
          onClose={() => setShowSaveModal(false)}
        />
      )}

      {showApplyConfirm && schemaData?.schemaContent && (
        <ApplyConfirmDialog
          currentSchema={schemaData.schemaContent}
          newSchema={editorContent}
          isApplying={isApplying}
          onConfirm={handleApplyConfirm}
          onCancel={() => setShowApplyConfirm(false)}
        />
      )}
    </div>
  );
}
