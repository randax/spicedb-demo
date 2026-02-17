"use client";

import { useParams, useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { createRepositorySchema, type CreateRepositoryFormData } from "@/lib/validators";
import { useApiClient } from "@/lib/use-api-client";
import type { RepositoryResponse } from "@/types/api";
import Container from "@/components/ui/Container";
import PageHeader from "@/components/ui/PageHeader";
import Card from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Textarea from "@/components/ui/Textarea";
import Checkbox from "@/components/ui/Checkbox";
import FormField from "@/components/ui/FormField";
import RadioGroup from "@/components/ui/RadioGroup";
import toast from "react-hot-toast";

export default function NewRepositoryPage() {
  const params = useParams();
  const router = useRouter();
  const api = useApiClient();
  const orgId = params.orgId as string;

  const {
    register,
    handleSubmit,
    watch,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<CreateRepositoryFormData>({
    resolver: zodResolver(createRepositorySchema),
    defaultValues: {
      visibility: "PUBLIC",
      initializeWithReadme: true,
    },
  });

  const visibility = watch("visibility");

  const onSubmit = async (data: CreateRepositoryFormData) => {
    try {
      const res = await api.post<RepositoryResponse>(`/organizations/${orgId}/repositories`, data);
      toast.success("Repository created");
      router.push(`/repos/${orgId}/${res.data.id}`);
    } catch {
      toast.error("Failed to create repository");
    }
  };

  return (
    <Container size="sm" className="py-6">
      <PageHeader title="Create Repository" description="A repository contains all project files and revision history" />

      <Card>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <FormField label="Repository name" required error={errors.name?.message} hint="Lowercase letters, numbers, hyphens, dots, and underscores">
            <Input {...register("name")} placeholder="my-project" />
          </FormField>

          <FormField label="Description" error={errors.description?.message}>
            <Textarea {...register("description")} placeholder="Short description of your repository" rows={3} />
          </FormField>

          <FormField label="Visibility">
            <RadioGroup
              name="visibility"
              value={visibility}
              onChange={(v) => setValue("visibility", v as "PUBLIC" | "PRIVATE")}
              options={[
                { value: "PUBLIC", label: "Public", description: "Anyone can see this repository" },
                { value: "PRIVATE", label: "Private", description: "Only people with access can see this repository" },
              ]}
            />
          </FormField>

          <Checkbox
            {...register("initializeWithReadme")}
            id="initReadme"
            label="Initialize this repository with a README"
          />

          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="secondary" onClick={() => router.back()}>Cancel</Button>
            <Button type="submit" variant="primary" loading={isSubmitting}>Create Repository</Button>
          </div>
        </form>
      </Card>
    </Container>
  );
}
