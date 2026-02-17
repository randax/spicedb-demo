import Container from "@/components/ui/Container";
import LoadingSkeleton from "@/components/ui/LoadingSkeleton";

export default function RepositoryLoading() {
  return (
    <Container className="py-6">
      <div className="flex items-start justify-between mb-6">
        <div className="flex items-center gap-3">
          <div className="skeleton h-6 w-6 rounded" />
          <div className="skeleton h-7 w-72" />
        </div>
        <div className="skeleton h-8 w-64 rounded-md" />
      </div>

      <div className="flex gap-4 border-b border-[var(--color-border)] mb-6">
        {Array.from({ length: 5 }).map((_, i) => (
          <div key={i} className="skeleton h-8 w-20 mb-2" />
        ))}
      </div>

      <div className="card">
        {Array.from({ length: 8 }).map((_, i) => (
          <div key={i} className="px-4 py-3 border-b border-[var(--color-border)] last:border-0">
            <div className="flex items-center gap-3">
              <div className="skeleton h-4 w-4" />
              <div className="skeleton h-4 w-32" />
              <div className="flex-1" />
              <div className="skeleton h-4 w-48 hidden md:block" />
              <div className="skeleton h-4 w-20" />
            </div>
          </div>
        ))}
      </div>
    </Container>
  );
}
