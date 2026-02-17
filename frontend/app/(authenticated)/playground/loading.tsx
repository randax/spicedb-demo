export default function PlaygroundLoading() {
  return (
    <div className="flex items-center justify-center min-h-[60vh]">
      <div className="text-center">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary-600 mx-auto mb-4" />
        <p className="text-sm text-[var(--color-text-muted)]">Loading Playground...</p>
      </div>
    </div>
  );
}
