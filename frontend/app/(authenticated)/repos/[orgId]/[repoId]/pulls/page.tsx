import { redirect } from "next/navigation";

interface Props {
  params: { orgId: string; repoId: string };
}

export default function PullsRedirectPage({ params }: Props) {
  // Redirect to repository page with pulls tab
  redirect(`/repos/${params.orgId}/${params.repoId}?tab=pulls`);
}
