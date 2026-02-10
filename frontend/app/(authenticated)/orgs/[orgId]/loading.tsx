import Container from "@/components/ui/Container";
import LoadingSkeleton from "@/components/ui/LoadingSkeleton";

export default function OrganizationLoading() {
  return (
    <Container className="py-6">
      <div className="flex items-start gap-4 mb-6">
        <div className="skeleton h-14 w-14 rounded-lg" />
        <div className="flex-1">
          <div className="skeleton h-8 w-48 mb-2" />
          <div className="skeleton h-4 w-72" />
        </div>
      </div>

      <div className="flex gap-4 border-b border-[var(--color-border)] mb-6">
        {Array.from({ length: 4 }).map((_, i) => (
          <div key={i} className="skeleton h-8 w-24 mb-2" />
        ))}
      </div>

      <div className="card">
        {Array.from({ length: 5 }).map((_, i) => (
          <div key={i} className="px-4 py-3 border-b border-[var(--color-border)] last:border-0">
            <LoadingSkeleton lines={2} />
          </div>
        ))}
      </div>
    </Container>
  );
}
