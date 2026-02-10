"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { updateTeamSchema, type UpdateTeamFormData } from "@/lib/validators";
import { useApiClient } from "@/lib/use-api-client";
import type { TeamResponse } from "@/types/api";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Textarea from "@/components/ui/Textarea";
import Select from "@/components/ui/Select";
import FormField from "@/components/ui/FormField";
import Card from "@/components/ui/Card";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import Section from "@/components/ui/Section";
import toast from "react-hot-toast";

interface SettingsTabProps {
  team: TeamResponse;
}

export default function SettingsTab({ team }: SettingsTabProps) {
  const router = useRouter();
  const api = useApiClient();
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deleting, setDeleting] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<UpdateTeamFormData>({
    resolver: zodResolver(updateTeamSchema),
    defaultValues: {
      name: team.name,
      description: team.description || "",
      privacy: team.privacy,
    },
  });

  const onSubmit = async (data: UpdateTeamFormData) => {
    try {
      await api.patch(`/teams/${team.id}`, data);
      toast.success("Team updated");
      router.refresh();
    } catch {
      toast.error("Failed to update team");
    }
  };

  const handleDelete = async () => {
    setDeleting(true);
    try {
      await api.delete(`/teams/${team.id}`);
      toast.success("Team deleted");
      router.push(`/orgs/${team.organizationId}`);
    } catch {
      toast.error("Failed to delete team");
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
            <FormField label="Team name" error={errors.name?.message}>
              <Input {...register("name")} />
            </FormField>

            <FormField label="Description" error={errors.description?.message}>
              <Textarea {...register("description")} rows={3} />
            </FormField>

            <FormField label="Privacy">
              <Select {...register("privacy")}>
                <option value="visible">Visible</option>
                <option value="secret">Secret</option>
              </Select>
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
              <h4 className="text-sm font-medium text-danger-700">Delete Team</h4>
              <p className="text-xs text-[var(--color-text-muted)]">Permanently delete this team</p>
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
        title="Delete Team"
        message={`Are you sure you want to delete "${team.name}"?`}
        confirmLabel="Delete Team"
        danger
        loading={deleting}
      />
    </div>
  );
}
