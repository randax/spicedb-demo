"use client";

import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { createBranchProtectionSchema, type CreateBranchProtectionFormData } from "@/lib/validators";
import { useApiClient } from "@/lib/use-api-client";
import type { BranchProtectionResponse } from "@/types/api";
import Modal from "@/components/ui/Modal";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Checkbox from "@/components/ui/Checkbox";
import FormField from "@/components/ui/FormField";
import toast from "react-hot-toast";

interface BranchProtectionModalProps {
  open: boolean;
  onClose: () => void;
  repositoryId: string;
  existingRule: BranchProtectionResponse | null;
  onSaved: (rule: BranchProtectionResponse) => void;
}

export default function BranchProtectionModal({
  open,
  onClose,
  repositoryId,
  existingRule,
  onSaved,
}: BranchProtectionModalProps) {
  const api = useApiClient();
  const {
    register,
    handleSubmit,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<CreateBranchProtectionFormData>({
    resolver: zodResolver(createBranchProtectionSchema),
    defaultValues: existingRule
      ? {
          branchPattern: existingRule.branchPattern,
          requirePullRequest: existingRule.requirePullRequest,
          requiredApprovals: existingRule.requiredApprovals,
          requireCodeOwnerApproval: existingRule.requireCodeOwnerApproval,
          requireStatusChecks: existingRule.requireStatusChecks,
        }
      : {
          branchPattern: "",
          requirePullRequest: true,
          requiredApprovals: 1,
          requireCodeOwnerApproval: false,
          requireStatusChecks: false,
        },
  });

  const requirePR = watch("requirePullRequest");

  const onSubmit = async (data: CreateBranchProtectionFormData) => {
    try {
      let res;
      if (existingRule) {
        res = await api.patch<BranchProtectionResponse>(
          `/branch-protection/${existingRule.id}`,
          data
        );
      } else {
        res = await api.post<BranchProtectionResponse>(
          `/repositories/${repositoryId}/branch-protection`,
          data
        );
      }
      onSaved(res.data);
      toast.success(existingRule ? "Rule updated" : "Rule created");
    } catch {
      toast.error("Failed to save protection rule");
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={existingRule ? "Edit Branch Protection" : "Add Branch Protection"}
      size="md"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <FormField
          label="Branch pattern"
          required
          error={errors.branchPattern?.message}
          hint="e.g., main, release/*, feature/*"
        >
          <Input {...register("branchPattern")} placeholder="main" />
        </FormField>

        <div className="space-y-3">
          <Checkbox
            {...register("requirePullRequest")}
            id="requirePR"
            label="Require pull request before merging"
          />

          {requirePR && (
            <div className="ml-6 space-y-3">
              <FormField label="Required approvals" error={errors.requiredApprovals?.message}>
                <Input
                  type="number"
                  min={0}
                  {...register("requiredApprovals", { valueAsNumber: true })}
                  className="w-24"
                />
              </FormField>

              <Checkbox
                {...register("requireCodeOwnerApproval")}
                id="requireCodeOwner"
                label="Require code owner approval"
              />
            </div>
          )}

          <Checkbox
            {...register("requireStatusChecks")}
            id="requireStatusChecks"
            label="Require status checks to pass"
          />
        </div>

        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" variant="primary" loading={isSubmitting}>
            {existingRule ? "Update Rule" : "Create Rule"}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
