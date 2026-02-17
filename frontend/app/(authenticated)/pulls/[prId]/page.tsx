import { requireAuth, getAccessToken } from "@/lib/session";
import { serverApi, ApiError } from "@/lib/api-client";
import type { PullRequestResponse, ReviewResponse, BranchProtectionResponse } from "@/types/api";
import Container from "@/components/ui/Container";
import PRHeader from "@/components/pullrequest/PRHeader";
import PRTabs from "@/components/pullrequest/PRTabs";
import PermissionDenied from "@/components/errors/PermissionDenied";
import { notFound } from "next/navigation";

interface Props {
  params: Promise<{ prId: string }>;
}

export default async function PullRequestPage({ params }: Props) {
  const { prId } = await params;
  await requireAuth();
  const token = await getAccessToken();

  let pullRequest: PullRequestResponse;
  let reviews: ReviewResponse[] = [];
  let protectionRules: BranchProtectionResponse[] = [];

  try {
    const prRes = await serverApi.get<PullRequestResponse>(`/api/pulls/${prId}`, { token });
    pullRequest = prRes.data;

    const [reviewsRes, rulesRes] = await Promise.all([
      serverApi.get<ReviewResponse[]>(`/api/pulls/${prId}/reviews`, { token }).catch(() => ({ data: [] as ReviewResponse[] })),
      serverApi.get<BranchProtectionResponse[]>(
        `/api/repositories/${pullRequest.repositoryId}/branch-protection`,
        { token }
      ).catch(() => ({ data: [] as BranchProtectionResponse[] })),
    ]);

    reviews = reviewsRes.data;
    protectionRules = rulesRes.data;
  } catch (error) {
    if (error instanceof ApiError) {
      if (error.status === 403) {
        const hint = typeof error.body?.hint === "string" ? error.body.hint : undefined;
        return (
          <Container className="py-6">
            <PermissionDenied
              action="view"
              resource={`pull_request/${prId}`}
              hint={hint}
              debugInfo={error.debugInfo}
              resourceType="pull_request"
              resourceId={prId}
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
      <PRHeader pullRequest={pullRequest} />
      <PRTabs
        pullRequest={pullRequest}
        reviews={reviews}
        protectionRules={protectionRules}
      />
    </Container>
  );
}
