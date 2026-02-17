import { requireAuth, getAccessToken } from "@/lib/session";
import { serverApi } from "@/lib/api-client";
import type { RepositoryResponse, BranchResponse, FileTreeNode } from "@/types/api";
import Container from "@/components/ui/Container";
import RepositoryHeader from "@/components/repository/RepositoryHeader";
import RepositoryTabs from "@/components/repository/RepositoryTabs";
import { notFound } from "next/navigation";

interface Props {
  params: { orgId: string; repoId: string };
}

export default async function RepositoryPage({ params }: Props) {
  await requireAuth();
  const token = await getAccessToken();

  let repository: RepositoryResponse;
  let branches: BranchResponse[] = [];
  let files: FileTreeNode[] = [];

  try {
    const repoRes = await serverApi.get<RepositoryResponse>(`/api/repositories/${params.repoId}`, { token });
    repository = repoRes.data;

    const [branchesRes, filesRes] = await Promise.all([
      serverApi.get<BranchResponse[]>(`/api/repositories/${params.repoId}/branches`, { token }).catch(() => ({ data: [] as BranchResponse[] })),
      serverApi.get<FileTreeNode[]>(`/api/repositories/${params.repoId}/files`, { token }).catch(() => ({ data: [] as FileTreeNode[] })),
    ]);

    branches = branchesRes.data;
    files = filesRes.data;
  } catch {
    notFound();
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
