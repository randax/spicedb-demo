import { redirect } from "next/navigation";

interface Props {
  params: Promise<{ orgId: string; repoId: string }>;
}

export default async function PullsRedirectPage({ params }: Props) {
  const { orgId, repoId } = await params;

  // Redirect to repository page with pulls tab
  redirect(`/repos/${orgId}/${repoId}?tab=pulls`);
}
