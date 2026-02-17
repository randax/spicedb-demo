"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { updateRepositorySchema, type UpdateRepositoryFormData } from "@/lib/validators";
import { useApiClient } from "@/lib/use-api-client";
import type { RepositoryResponse } from "@/types/api";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Textarea from "@/components/ui/Textarea";
import Select from "@/components/ui/Select";
import FormField from "@/components/ui/FormField";
import Card from "@/components/ui/Card";
import Section from "@/components/ui/Section";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import AccessManagement from "./AccessManagement";
import BranchProtectionRules from "./BranchProtectionRules";
import toast from "react-hot-toast";

interface SettingsTabProps {
  repository: RepositoryResponse;
}

export default function SettingsTab({ repository }: SettingsTabProps) {
  const router = useRouter();
  const api = useApiClient();
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deleting, setDeleting] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<UpdateRepositoryFormData>({
    resolver: zodResolver(updateRepositorySchema),
    defaultValues: {
      description: repository.description || "",
      visibility: repository.visibility,
      defaultBranch: repository.defaultBranch,
    },
  });

  const onSubmit = async (data: UpdateRepositoryFormData) => {
    try {
      await api.patch(`/repositories/${repository.id}`, data);
      toast.success("Repository updated");
      router.refresh();
    } catch {
      toast.error("Failed to update repository");
    }
  };

  const handleDelete = async () => {
    setDeleting(true);
    try {
      await api.delete(`/repositories/${repository.id}`);
      toast.success("Repository deleted");
      router.push(`/orgs/${repository.organizationId}`);
    } catch {
      toast.error("Failed to delete repository");
    } finally {
      setDeleting(false);
      setDeleteOpen(false);
    }
  };

  return (
    <div className="max-w-2xl space-y-8">
      <Section title="General">
        <Card>
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            <FormField label="Repository name">
              <Input
                value={repository.name}
                disabled
                className="bg-[var(--color-bg-subtle)] text-[var(--color-text-muted)]"
              />
            </FormField>

            <FormField label="Description" error={errors.description?.message}>
              <Textarea {...register("description")} rows={3} />
            </FormField>

            <FormField label="Visibility">
              <Select {...register("visibility")}>
                <option value="PUBLIC">Public</option>
                <option value="PRIVATE">Private</option>
              </Select>
            </FormField>

            <FormField label="Default branch" error={errors.defaultBranch?.message}>
              <Input {...register("defaultBranch")} />
            </FormField>

            <div className="flex justify-end">
              <Button type="submit" variant="primary" loading={isSubmitting}>Save Changes</Button>
            </div>
          </form>
        </Card>
      </Section>

      <AccessManagement repositoryId={repository.id} />
      <BranchProtectionRules repositoryId={repository.id} />

      <Section title="Danger Zone">
        <Card className="border-danger-200">
          <div className="flex items-center justify-between">
            <div>
              <h4 className="text-sm font-medium text-danger-700">Delete Repository</h4>
              <p className="text-xs text-[var(--color-text-muted)]">Permanently delete this repository and all its data</p>
            </div>
            <Button variant="danger" size="sm" onClick={() => setDeleteOpen(true)}>Delete</Button>
          </div>
        </Card>
      </Section>

      <ConfirmDialog
        open={deleteOpen}
        onClose={() => setDeleteOpen(false)}
        onConfirm={handleDelete}
        title="Delete Repository"
        message={`Are you sure you want to delete "${repository.name}"? This action cannot be undone.`}
        confirmLabel="Delete Repository"
        danger
        loading={deleting}
      />
    </div>
  );
}
