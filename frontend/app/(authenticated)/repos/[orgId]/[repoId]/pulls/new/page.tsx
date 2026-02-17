"use client";

import { useParams, useRouter } from "next/navigation";
import { useState, useEffect } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { createPullRequestSchema, type CreatePullRequestFormData } from "@/lib/validators";
import { useApiClient } from "@/lib/use-api-client";
import type { PullRequestResponse, BranchResponse } from "@/types/api";
import Container from "@/components/ui/Container";
import PageHeader from "@/components/ui/PageHeader";
import Card from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Textarea from "@/components/ui/Textarea";
import Select from "@/components/ui/Select";
import FormField from "@/components/ui/FormField";
import LoadingSpinner from "@/components/ui/LoadingSpinner";
import toast from "react-hot-toast";

export default function NewPullRequestPage() {
  const params = useParams();
  const router = useRouter();
  const api = useApiClient();
  const repoId = params.repoId as string;
  const orgId = params.orgId as string;
  const [branches, setBranches] = useState<BranchResponse[]>([]);
  const [loadingBranches, setLoadingBranches] = useState(true);

  useEffect(() => {
    api
      .get<BranchResponse[]>(`/repositories/${repoId}/branches`)
      .then((res) => setBranches(res.data))
      .catch(() => {})
      .finally(() => setLoadingBranches(false));
  }, [repoId, api]);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<CreatePullRequestFormData>({
    resolver: zodResolver(createPullRequestSchema),
    defaultValues: {
      baseBranch: "main",
    },
  });

  const onSubmit = async (data: CreatePullRequestFormData) => {
    try {
      const res = await api.post<PullRequestResponse>(`/repositories/${repoId}/pulls`, data);
      toast.success("Pull request created");
      router.push(`/pulls/${res.data.id}`);
    } catch {
      toast.error("Failed to create pull request");
    }
  };

  if (loadingBranches) {
    return (
      <Container size="sm" className="py-6">
        <div className="flex justify-center py-12"><LoadingSpinner /></div>
      </Container>
    );
  }

  return (
    <Container size="sm" className="py-6">
      <PageHeader title="Create Pull Request" description="Compare changes and request reviews" />

      <Card>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <FormField label="Base branch" required error={errors.baseBranch?.message}>
              <Select {...register("baseBranch")}>
                {branches.map((b) => (
                  <option key={b.name} value={b.name}>{b.name}</option>
                ))}
              </Select>
            </FormField>

            <FormField label="Head branch" required error={errors.headBranch?.message}>
              <Select {...register("headBranch")}>
                <option value="">Select branch...</option>
                {branches.map((b) => (
                  <option key={b.name} value={b.name}>{b.name}</option>
                ))}
              </Select>
            </FormField>
          </div>

          <FormField label="Title" required error={errors.title?.message}>
            <Input {...register("title")} placeholder="Pull request title" />
          </FormField>

          <FormField label="Description" error={errors.description?.message}>
            <Textarea {...register("description")} placeholder="Describe your changes..." rows={6} />
          </FormField>

          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="secondary" onClick={() => router.back()}>Cancel</Button>
            <Button type="submit" variant="primary" loading={isSubmitting}>Create Pull Request</Button>
          </div>
        </form>
      </Card>
    </Container>
  );
}
