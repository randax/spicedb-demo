import Container from "@/components/ui/Container";
import LoadingSkeleton from "@/components/ui/LoadingSkeleton";

export default function PullRequestLoading() {
  return (
    <Container className="py-6">
      <div className="mb-6">
        <div className="skeleton h-7 w-96 mb-3" />
        <div className="flex items-center gap-3">
          <div className="skeleton h-5 w-16 rounded-full" />
          <div className="skeleton h-5 w-72" />
        </div>
      </div>

      <div className="flex gap-4 border-b border-[var(--color-border)] mb-6">
        {Array.from({ length: 3 }).map((_, i) => (
          <div key={i} className="skeleton h-8 w-28 mb-2" />
        ))}
      </div>

      <div className="max-w-3xl space-y-4">
        <div className="card p-4">
          <LoadingSkeleton lines={4} />
        </div>
        <div className="card p-4">
          <LoadingSkeleton avatar lines={2} />
        </div>
      </div>
    </Container>
  );
}
