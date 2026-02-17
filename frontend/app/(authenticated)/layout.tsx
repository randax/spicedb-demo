import { requireAuth } from "@/lib/session";
import Navigation from "@/components/layout/Navigation";
import DebugPanel from "@/components/debug/DebugPanel";
import { WebSocketProvider } from "@/components/providers/WebSocketProvider";

export default async function AuthenticatedLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  await requireAuth();

  return (
    <WebSocketProvider>
      <div className="min-h-screen bg-[var(--color-bg)]">
        <Navigation />
        <main className="relative">
          {children}
        </main>
        <DebugPanel />
      </div>
    </WebSocketProvider>
  );
}
