"use client";

import { useState, useCallback } from "react";
import useSWR from "swr";
import toast from "react-hot-toast";
import { swrFetcher } from "@/lib/api-client";
import { deleteAssertion, runValidation, runSingleAssertion } from "@/lib/playground-api";
import AssertionList from "./AssertionList";
import AddAssertionModal from "./AddAssertionModal";
import EditAssertionModal from "./EditAssertionModal";
import ValidationRunner from "./ValidationRunner";
import type { AssertionResponse, ValidationResultResponse } from "@/types/playground";
import { PlusIcon, PlayIcon } from "@heroicons/react/24/outline";

export default function AssertionsTab() {
  const { data: assertions, mutate, isLoading } = useSWR<AssertionResponse[]>(
    "/playground/assertions",
    swrFetcher
  );

  const [showAddModal, setShowAddModal] = useState(false);
  const [editingAssertion, setEditingAssertion] = useState<AssertionResponse | null>(null);
  const [validationResult, setValidationResult] = useState<ValidationResultResponse | null>(null);
  const [isRunning, setIsRunning] = useState(false);

  const handleDelete = useCallback(
    async (id: string) => {
      if (!confirm("Delete this assertion?")) return;
      try {
        await deleteAssertion(id);
        await mutate();
        toast.success("Assertion deleted");
      } catch (err) {
        toast.error("Failed to delete: " + (err instanceof Error ? err.message : "Unknown error"));
      }
    },
    [mutate]
  );

  const handleCreated = useCallback(async () => {
    await mutate();
    setShowAddModal(false);
    toast.success("Assertion created");
  }, [mutate]);

  const handleUpdated = useCallback(async () => {
    await mutate();
    setEditingAssertion(null);
    toast.success("Assertion updated");
  }, [mutate]);

  const handleRunAll = useCallback(async () => {
    setIsRunning(true);
    try {
      const result = await runValidation();
      setValidationResult(result);
      if (result.failed === 0) {
        toast.success(`All ${result.totalAssertions} assertions passed!`);
      } else {
        toast.error(`${result.failed} of ${result.totalAssertions} assertions failed`);
      }
    } catch (err) {
      toast.error("Validation failed: " + (err instanceof Error ? err.message : "Unknown error"));
    } finally {
      setIsRunning(false);
    }
  }, []);

  const handleRunSingle = useCallback(async (id: string) => {
    const result = await runSingleAssertion(id);
    if (result.passed) {
      toast.success("Assertion passed");
    } else {
      toast.error("Assertion failed");
    }
    return result;
  }, []);

  return (
    <div className="flex flex-col h-full">
      {/* Toolbar */}
      <div className="flex items-center justify-between px-4 py-2 border-b border-[var(--color-border)] bg-[var(--color-bg)]">
        <span className="text-xs text-[var(--color-text-muted)]">
          {assertions ? `${assertions.length} assertion(s)` : "Loading..."}
        </span>
        <div className="flex items-center gap-2">
          <button
            onClick={handleRunAll}
            disabled={isRunning || !assertions?.length}
            className="flex items-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-success-600 text-white hover:bg-success-700 disabled:opacity-50 transition-colors"
          >
            {isRunning ? (
              <span className="animate-spin h-4 w-4 border-2 border-white border-t-transparent rounded-full" />
            ) : (
              <PlayIcon className="h-4 w-4" />
            )}
            Run All
          </button>
          <button
            onClick={() => setShowAddModal(true)}
            className="flex items-center gap-1.5 px-3 py-1.5 text-sm font-medium rounded-md bg-primary-600 text-white hover:bg-primary-700 transition-colors"
          >
            <PlusIcon className="h-4 w-4" />
            Add Assertion
          </button>
        </div>
      </div>

      {/* Validation Summary */}
      {validationResult && <ValidationRunner result={validationResult} />}

      {/* Assertion List */}
      <div className="flex-1 overflow-auto">
        {isLoading ? (
          <div className="flex items-center justify-center py-12">
            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-primary-600" />
          </div>
        ) : assertions && assertions.length > 0 ? (
          <AssertionList
            assertions={assertions}
            validationResult={validationResult}
            onDelete={handleDelete}
            onEdit={setEditingAssertion}
            onRunSingle={handleRunSingle}
          />
        ) : (
          <div className="flex flex-col items-center justify-center py-12 text-center">
            <p className="text-sm text-[var(--color-text-muted)]">No assertions yet</p>
            <p className="text-xs text-[var(--color-text-subtle)] mt-1">
              Create assertions to verify permission expectations
            </p>
          </div>
        )}
      </div>

      {showAddModal && (
        <AddAssertionModal onCreated={handleCreated} onClose={() => setShowAddModal(false)} />
      )}

      {editingAssertion && (
        <EditAssertionModal
          assertion={editingAssertion}
          onUpdated={handleUpdated}
          onClose={() => setEditingAssertion(null)}
        />
      )}
    </div>
  );
}
