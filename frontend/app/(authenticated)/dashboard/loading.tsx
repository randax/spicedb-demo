import Container from "@/components/ui/Container";
import LoadingSkeleton from "@/components/ui/LoadingSkeleton";

export default function DashboardLoading() {
  return (
    <Container className="py-6">
      {/* Header skeleton */}
      <div className="mb-6">
        <div className="skeleton h-8 w-64 mb-2" />
        <div className="skeleton h-4 w-96" />
      </div>

      {/* Organizations skeleton */}
      <div className="mb-8">
        <div className="skeleton h-6 w-40 mb-4" />
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {Array.from({ length: 3 }).map((_, i) => (
            <div key={i} className="card p-4">
              <LoadingSkeleton lines={3} />
            </div>
          ))}
        </div>
      </div>

      {/* Repositories skeleton */}
      <div>
        <div className="skeleton h-6 w-48 mb-4" />
        <div className="card">
          {Array.from({ length: 5 }).map((_, i) => (
            <div key={i} className="px-4 py-3 border-b border-[var(--color-border)] last:border-0">
              <LoadingSkeleton lines={2} />
            </div>
          ))}
        </div>
      </div>
    </Container>
  );
}
