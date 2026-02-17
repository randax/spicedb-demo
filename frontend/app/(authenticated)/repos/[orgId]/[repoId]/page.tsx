import { requireAuth, getAccessToken } from "@/lib/session";
import { serverApi, ApiError } from "@/lib/api-client";
import type { RepositoryResponse, BranchResponse, FileTreeNode } from "@/types/api";
import Container from "@/components/ui/Container";
import RepositoryHeader from "@/components/repository/RepositoryHeader";
import RepositoryTabs from "@/components/repository/RepositoryTabs";
import PermissionDenied from "@/components/errors/PermissionDenied";
import { notFound } from "next/navigation";

interface Props {
  params: Promise<{ orgId: string; repoId: string }>;
}

export default async function RepositoryPage({ params }: Props) {
  const { repoId } = await params;
  await requireAuth();
  const token = await getAccessToken();

  let repository: RepositoryResponse;
  let branches: BranchResponse[] = [];
  let files: FileTreeNode[] = [];

  try {
    const repoRes = await serverApi.get<RepositoryResponse>(`/api/repositories/${repoId}`, { token });
    repository = repoRes.data;

    const [branchesRes, filesRes] = await Promise.all([
      serverApi.get<BranchResponse[]>(`/api/repositories/${repoId}/branches`, { token }).catch(() => ({ data: [] as BranchResponse[] })),
      serverApi.get<FileTreeNode[]>(`/api/repositories/${repoId}/files`, { token }).catch(() => ({ data: [] as FileTreeNode[] })),
    ]);

    branches = branchesRes.data;
    files = filesRes.data;
  } catch (error) {
    if (error instanceof ApiError) {
      if (error.status === 403) {
        const hint = typeof error.body?.hint === "string" ? error.body.hint : undefined;
        return (
          <Container className="py-6">
            <PermissionDenied
              action="view"
              resource={`repository/${repoId}`}
              hint={hint}
              debugInfo={error.debugInfo}
              resourceType="repository"
              resourceId={repoId}
            />
          </Container>
        );
      }

      if (error.status === 404) {
        notFound();
      }
    }

    throw error;
  }

  return (
    <Container className="py-6">
      <RepositoryHeader repository={repository} />
      <RepositoryTabs
        repository={repository}
        branches={branches}
        files={files}
      />
    </Container>
  );
}
