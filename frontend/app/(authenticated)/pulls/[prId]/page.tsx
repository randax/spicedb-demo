import { requireAuth, getAccessToken } from "@/lib/session";
import { serverApi } from "@/lib/api-client";
import type { PullRequestResponse, ReviewResponse, BranchProtectionResponse } from "@/types/api";
import Container from "@/components/ui/Container";
import PRHeader from "@/components/pullrequest/PRHeader";
import PRTabs from "@/components/pullrequest/PRTabs";
import { notFound } from "next/navigation";

interface Props {
  params: { prId: string };
}

export default async function PullRequestPage({ params }: Props) {
  await requireAuth();
  const token = await getAccessToken();

  let pullRequest: PullRequestResponse;
  let reviews: ReviewResponse[] = [];
  let protectionRules: BranchProtectionResponse[] = [];

  try {
    const prRes = await serverApi.get<PullRequestResponse>(`/api/pulls/${params.prId}`, { token });
    pullRequest = prRes.data;

    const [reviewsRes, rulesRes] = await Promise.all([
      serverApi.get<ReviewResponse[]>(`/api/pulls/${params.prId}/reviews`, { token }).catch(() => ({ data: [] as ReviewResponse[] })),
      serverApi.get<BranchProtectionResponse[]>(
        `/api/repositories/${pullRequest.repositoryId}/branch-protection`,
        { token }
      ).catch(() => ({ data: [] as BranchProtectionResponse[] })),
    ]);

    reviews = reviewsRes.data;
    protectionRules = rulesRes.data;
  } catch {
    notFound();
  }

  return (
    <Container className="py-6">
      <PRHeader pullRequest={pullRequest} />
      <PRTabs
        pullRequest={pullRequest}
        reviews={reviews}
        protectionRules={protectionRules}
      />
    </Container>
  );
}
