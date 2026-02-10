"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { updateOrganizationSchema, type UpdateOrganizationFormData } from "@/lib/validators";
import { useApiClient } from "@/lib/use-api-client";
import type { OrganizationResponse } from "@/types/api";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Textarea from "@/components/ui/Textarea";
import FormField from "@/components/ui/FormField";
import Card from "@/components/ui/Card";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import Section from "@/components/ui/Section";
import toast from "react-hot-toast";

interface SettingsTabProps {
  organization: OrganizationResponse;
}

export default function SettingsTab({ organization }: SettingsTabProps) {
  const router = useRouter();
  const api = useApiClient();
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deleting, setDeleting] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<UpdateOrganizationFormData>({
    resolver: zodResolver(updateOrganizationSchema),
    defaultValues: {
      displayName: organization.displayName || "",
      description: organization.description || "",
    },
  });

  const onSubmit = async (data: UpdateOrganizationFormData) => {
    try {
      await api.patch(`/organizations/${organization.id}`, data);
      toast.success("Organization updated");
      router.refresh();
    } catch {
      toast.error("Failed to update organization");
    }
  };

  const handleDelete = async () => {
    setDeleting(true);
    try {
      await api.delete(`/organizations/${organization.id}`);
      toast.success("Organization deleted");
      router.push("/dashboard");
    } catch {
      toast.error("Failed to delete organization");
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
            <FormField label="Organization name" hint="This is the URL-friendly name">
              <Input value={organization.name} disabled className="bg-neutral-50" />
            </FormField>

            <FormField label="Display name" error={errors.displayName?.message}>
              <Input {...register("displayName")} placeholder="Display name" />
            </FormField>

            <FormField label="Description" error={errors.description?.message}>
              <Textarea {...register("description")} placeholder="Describe your organization..." rows={3} />
            </FormField>

            <div className="flex justify-end">
              <Button type="submit" variant="primary" loading={isSubmitting}>
                Save Changes
              </Button>
            </div>
          </form>
        </Card>
      </Section>

      <Section title="Danger Zone">
        <Card className="border-danger-200">
          <div className="flex items-center justify-between">
            <div>
              <h4 className="text-sm font-medium text-danger-700">Delete Organization</h4>
              <p className="text-xs text-[var(--color-text-muted)]">
                Permanently delete this organization and all its data
              </p>
            </div>
            <Button variant="danger" size="sm" onClick={() => setDeleteOpen(true)}>
              Delete
            </Button>
          </div>
        </Card>
      </Section>

      <ConfirmDialog
        open={deleteOpen}
        onClose={() => setDeleteOpen(false)}
        onConfirm={handleDelete}
        title="Delete Organization"
        message={`Are you sure you want to delete "${organization.name}"? This action cannot be undone. All repositories, teams, and members will be permanently removed.`}
        confirmLabel="Delete Organization"
        danger
        loading={deleting}
      />
    </div>
  );
}
