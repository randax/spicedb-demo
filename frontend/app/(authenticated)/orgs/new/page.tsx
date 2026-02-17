"use client";

import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { createOrganizationSchema, type CreateOrganizationFormData } from "@/lib/validators";
import { useApiClient } from "@/lib/use-api-client";
import type { OrganizationResponse } from "@/types/api";
import Container from "@/components/ui/Container";
import PageHeader from "@/components/ui/PageHeader";
import Card from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Textarea from "@/components/ui/Textarea";
import FormField from "@/components/ui/FormField";
import toast from "react-hot-toast";

export default function NewOrganizationPage() {
  const router = useRouter();
  const api = useApiClient();

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<CreateOrganizationFormData>({
    resolver: zodResolver(createOrganizationSchema),
  });

  const onSubmit = async (data: CreateOrganizationFormData) => {
    try {
      const res = await api.post<OrganizationResponse>("/organizations", data);
      toast.success("Organization created");
      router.push(`/orgs/${res.data.id}`);
    } catch {
      toast.error("Failed to create organization");
    }
  };

  return (
    <Container size="sm" className="py-6">
      <PageHeader
        title="Create Organization"
        description="Organizations let you manage teams, repositories, and access control"
      />

      <Card>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <FormField label="Name" required error={errors.name?.message} hint="Lowercase letters, numbers, and hyphens only">
            <Input {...register("name")} placeholder="my-organization" />
          </FormField>

          <FormField label="Display Name" error={errors.displayName?.message}>
            <Input {...register("displayName")} placeholder="My Organization" />
          </FormField>

          <FormField label="Description" error={errors.description?.message}>
            <Textarea {...register("description")} placeholder="What does your organization do?" rows={3} />
          </FormField>

          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="secondary" onClick={() => router.back()}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" loading={isSubmitting}>
              Create Organization
            </Button>
          </div>
        </form>
      </Card>
    </Container>
  );
}
