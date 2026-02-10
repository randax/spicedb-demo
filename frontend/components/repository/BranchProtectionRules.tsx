"use client";

import { useState, useEffect } from "react";
import { useApiClient } from "@/lib/use-api-client";
import type { BranchProtectionResponse } from "@/types/api";
import Section from "@/components/ui/Section";
import Card from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import Badge from "@/components/ui/Badge";
import LoadingSpinner from "@/components/ui/LoadingSpinner";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import BranchProtectionModal from "./BranchProtectionModal";
import { PlusIcon, PencilIcon, TrashIcon, ShieldCheckIcon } from "@heroicons/react/24/outline";
import toast from "react-hot-toast";

interface BranchProtectionRulesProps {
  repositoryId: string;
}

export default function BranchProtectionRules({ repositoryId }: BranchProtectionRulesProps) {
  const api = useApiClient();
  const [rules, setRules] = useState<BranchProtectionResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingRule, setEditingRule] = useState<BranchProtectionResponse | null>(null);
  const [deletingRule, setDeletingRule] = useState<BranchProtectionResponse | null>(null);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    api
      .get<BranchProtectionResponse[]>(`/repositories/${repositoryId}/branch-protection`)
      .then((res) => setRules(res.data))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [repositoryId, api]);

  const handleDelete = async () => {
    if (!deletingRule) return;
    setDeleting(true);
    try {
      await api.delete(`/branch-protection/${deletingRule.id}`);
      setRules((prev) => prev.filter((r) => r.id !== deletingRule.id));
      toast.success("Protection rule deleted");
    } catch {
      toast.error("Failed to delete rule");
    } finally {
      setDeleting(false);
      setDeletingRule(null);
    }
  };

  return (
    <Section
      title="Branch Protection"
      description="Define rules to protect important branches"
      actions={
        <Button variant="secondary" size="sm" onClick={() => { setEditingRule(null); setModalOpen(true); }}>
          <PlusIcon className="h-4 w-4" />
          Add Rule
        </Button>
      }
    >
      <Card>
        {loading ? (
          <div className="flex justify-center py-4"><LoadingSpinner /></div>
        ) : rules.length > 0 ? (
          <div className="divide-y divide-[var(--color-border)] -mx-4 -my-4">
            {rules.map((rule) => (
              <div key={rule.id} className="px-4 py-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <ShieldCheckIcon className="h-4 w-4 text-success-600" />
                    <code className="text-sm font-medium">{rule.branchPattern}</code>
                  </div>
                  <div className="flex items-center gap-1">
                    <button
                      onClick={() => { setEditingRule(rule); setModalOpen(true); }}
                      className="p-1 rounded text-[var(--color-text-muted)] hover:text-primary-600"
                      aria-label="Edit rule"
                    >
                      <PencilIcon className="h-4 w-4" />
                    </button>
                    <button
                      onClick={() => setDeletingRule(rule)}
                      className="p-1 rounded text-[var(--color-text-muted)] hover:text-danger-600"
                      aria-label="Delete rule"
                    >
                      <TrashIcon className="h-4 w-4" />
                    </button>
                  </div>
                </div>
                <div className="flex flex-wrap gap-2 mt-2">
                  {rule.requirePullRequest && <Badge variant="info">Require PR</Badge>}
                  {rule.requiredApprovals > 0 && <Badge variant="info">{rule.requiredApprovals} approvals</Badge>}
                  {rule.requireCodeOwnerApproval && <Badge variant="info">Code owner review</Badge>}
                  {rule.requireStatusChecks && <Badge variant="info">Status checks</Badge>}
                  {rule.requiredReviewerTeams.length > 0 && (
                    <Badge variant="neutral">{rule.requiredReviewerTeams.length} required teams</Badge>
                  )}
                </div>
              </div>
            ))}
          </div>
        ) : (
          <p className="text-sm text-[var(--color-text-muted)] text-center py-4">
            No branch protection rules configured
          </p>
        )}
      </Card>

      <BranchProtectionModal
        open={modalOpen}
        onClose={() => { setModalOpen(false); setEditingRule(null); }}
        repositoryId={repositoryId}
        existingRule={editingRule}
        onSaved={(rule) => {
          if (editingRule) {
            setRules((prev) => prev.map((r) => (r.id === rule.id ? rule : r)));
          } else {
            setRules((prev) => [...prev, rule]);
          }
          setModalOpen(false);
          setEditingRule(null);
        }}
      />

      <ConfirmDialog
        open={!!deletingRule}
        onClose={() => setDeletingRule(null)}
        onConfirm={handleDelete}
        title="Delete Protection Rule"
        message={`Delete the protection rule for "${deletingRule?.branchPattern}"?`}
        confirmLabel="Delete"
        danger
        loading={deleting}
      />
    </Section>
  );
}
