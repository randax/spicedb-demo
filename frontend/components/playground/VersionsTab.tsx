"use client";

import { useState, useCallback } from "react";
import useSWR, { mutate as globalMutate } from "swr";
import toast from "react-hot-toast";
import { swrFetcher } from "@/lib/api-client";
import { rollbackVersion, compareVersions } from "@/lib/playground-api";
import VersionList from "./VersionList";
import SaveVersionModal from "./SaveVersionModal";
import VersionDiffViewer from "./VersionDiffViewer";
import RollbackConfirmDialog from "./RollbackConfirmDialog";
import type { SchemaResponse, SchemaVersionResponse } from "@/types/playground";
import { saveVersion } from "@/lib/playground-api";
import {
  PLAYGROUND_SCHEMA_ROLLBACK_EVENT,
  type PlaygroundSchemaRollbackEventDetail,
} from "@/lib/playground-events";
import { BookmarkIcon } from "@heroicons/react/24/outline";

export default function VersionsTab() {
  const { data: versions, mutate, isLoading } = useSWR<SchemaVersionResponse[]>(
    "/playground/schema/versions",
    swrFetcher
  );

  const { data: schemaData } = useSWR<SchemaResponse>(
    "/playground/schema",
    swrFetcher
  );

  const [showSaveModal, setShowSaveModal] = useState(false);
  const [diffVersions, setDiffVersions] = useState<[string, string] | null>(null);
  const [diffLines, setDiffLines] = useState<string[] | null>(null);
  const [rollbackTarget, setRollbackTarget] = useState<SchemaVersionResponse | null>(null);
  const [isRollingBack, setIsRollingBack] = useState(false);

  const handleSaveVersion = useCallback(
    async (name: string, description?: string) => {
      try {
        await saveVersion({ name, description });
        await mutate();
        toast.success("Version saved");
        setShowSaveModal(false);
      } catch (err) {
        toast.error("Failed to save: " + (err instanceof Error ? err.message : "Unknown error"));
      }
    },
    [mutate]
  );

  const handleCompare = useCallback(
    async (version1Id: string, version2Id: string) => {
      try {
        const result = await compareVersions(version1Id, version2Id);
        setDiffVersions([version1Id, version2Id]);
        setDiffLines(result.diff);
      } catch (err) {
        toast.error("Failed to compare: " + (err instanceof Error ? err.message : "Unknown error"));
      }
    },
    []
  );

  const handleRollback = useCallback(
    async (versionId: string) => {
      setIsRollingBack(true);
      try {
        const rolledBackVersion = await rollbackVersion(versionId);
        await Promise.all([
          mutate(),
          globalMutate("/playground/schema", {
            schemaContent: rolledBackVersion.schemaContent,
            currentVersion: rolledBackVersion.versionNumber,
            lastModified: rolledBackVersion.createdAt,
          }, { revalidate: true }),
          globalMutate("/playground/schema/versions"),
        ]);
        window.dispatchEvent(
          new CustomEvent<PlaygroundSchemaRollbackEventDetail>(
            PLAYGROUND_SCHEMA_ROLLBACK_EVENT,
            {
              detail: {
                schemaContent: rolledBackVersion.schemaContent,
                versionNumber: rolledBackVersion.versionNumber,
              },
            }
          )
        );
        toast.success(`Rollback successful (${rolledBackVersion.versionNumber})`);
        setRollbackTarget(null);
      } catch (err) {
        toast.error("Rollback failed: " + (err instanceof Error ? err.message : "Unknown error"));
      } finally {
        setIsRollingBack(false);
      }
    },
    [mutate]
  );

  return (
    <div className="flex flex-col h-full">
      {/* Toolbar */}
      <div className="flex items-center justify-between px-4 py-2 border-b border-[var(--color-border)] bg-[var(--color-bg)]">
        <span className="text-xs text-[var(--color-text-muted)]">
          {versions ? `${versions.length} version(s)` : "Loading..."}
        </span>
        <button
          onClick={() => setShowSaveModal(true)}
          className="flex items-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 transition-colors"
        >
          <BookmarkIcon className="h-4 w-4" />
          Save Current Version
        </button>
      </div>

      {/* Version List */}
      <div className="flex-1 overflow-auto">
        {isLoading ? (
          <div className="flex items-center justify-center py-12">
            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-primary-600" />
          </div>
        ) : versions && versions.length > 0 ? (
          <VersionList
            versions={versions}
            onCompare={handleCompare}
            onRollback={(version) => setRollbackTarget(version)}
          />
        ) : (
          <div className="flex flex-col items-center justify-center py-12 text-center">
            <p className="text-sm text-[var(--color-text-muted)]">No versions saved yet</p>
            <p className="text-xs text-[var(--color-text-subtle)] mt-1">
              Save the current schema as a version to track changes
            </p>
          </div>
        )}
      </div>

      {showSaveModal && (
        <SaveVersionModal onSave={handleSaveVersion} onClose={() => setShowSaveModal(false)} />
      )}

      {diffLines && (
        <VersionDiffViewer diff={diffLines} onClose={() => setDiffLines(null)} />
      )}

      {rollbackTarget && schemaData && (
        <RollbackConfirmDialog
          version={rollbackTarget}
          currentSchema={schemaData.schemaContent}
          isRollingBack={isRollingBack}
          onConfirm={() => handleRollback(rollbackTarget.id)}
          onCancel={() => setRollbackTarget(null)}
        />
      )}
    </div>
  );
}
