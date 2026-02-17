"use client";

import { useParams, useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { createTeamSchema, type CreateTeamFormData } from "@/lib/validators";
import { useApiClient } from "@/lib/use-api-client";
import type { TeamResponse } from "@/types/api";
import Container from "@/components/ui/Container";
import PageHeader from "@/components/ui/PageHeader";
import Card from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Textarea from "@/components/ui/Textarea";
import Select from "@/components/ui/Select";
import FormField from "@/components/ui/FormField";
import toast from "react-hot-toast";

export default function NewTeamPage() {
  const params = useParams();
  const router = useRouter();
  const api = useApiClient();
  const orgId = params.orgId as string;

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<CreateTeamFormData>({
    resolver: zodResolver(createTeamSchema),
    defaultValues: {
      privacy: "visible",
    },
  });

  const onSubmit = async (data: CreateTeamFormData) => {
    try {
      const res = await api.post<TeamResponse>(`/organizations/${orgId}/teams`, data);
      toast.success("Team created");
      router.push(`/teams/${res.data.id}`);
    } catch {
      toast.error("Failed to create team");
    }
  };

  return (
    <Container size="sm" className="py-6">
      <PageHeader title="Create Team" description="Teams help you organize members and manage repository access" />

      <Card>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <FormField label="Team Name" required error={errors.name?.message}>
            <Input {...register("name")} placeholder="engineering" />
          </FormField>

          <FormField label="Description" error={errors.description?.message}>
            <Textarea {...register("description")} placeholder="What does this team do?" rows={3} />
          </FormField>

          <FormField label="Privacy">
            <Select {...register("privacy")}>
              <option value="visible">Visible - Anyone in the organization can see this team</option>
              <option value="secret">Secret - Only team members can see this team</option>
            </Select>
          </FormField>

          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="secondary" onClick={() => router.back()}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" loading={isSubmitting}>
              Create Team
            </Button>
          </div>
        </form>
      </Card>
    </Container>
  );
}
