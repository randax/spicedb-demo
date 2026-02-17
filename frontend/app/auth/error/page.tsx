import Link from "next/link";
import { ExclamationCircleIcon } from "@heroicons/react/24/outline";
import Button from "@/components/ui/Button";

const errorMessages: Record<string, { title: string; description: string }> = {
  Configuration: {
    title: "Configuration Error",
    description: "There is a problem with the authentication configuration. Please contact the administrator.",
  },
  AccessDenied: {
    title: "Access Denied",
    description: "You do not have permission to sign in. Please contact the administrator if you believe this is a mistake.",
  },
  Verification: {
    title: "Verification Error",
    description: "The verification link may have expired or already been used. Please try signing in again.",
  },
  Default: {
    title: "Authentication Error",
    description: "An error occurred during authentication. Please try again.",
  },
};

interface AuthErrorPageProps {
  searchParams: Promise<{
    error?: string;
  }>;
}

export default async function AuthErrorPage({ searchParams }: AuthErrorPageProps) {
  const params = await searchParams;
  const errorType = params.error || "Default";
  const errorInfo = errorMessages[errorType] || errorMessages.Default;

  return (
    <main className="flex min-h-screen flex-col items-center justify-center p-8">
      <div className="text-center max-w-md">
        <ExclamationCircleIcon className="h-16 w-16 text-danger-500 mx-auto mb-4" />
        <h1 className="text-xl font-semibold mb-2">{errorInfo.title}</h1>
        <p className="text-sm text-[var(--color-text-muted)] mb-6">
          {errorInfo.description}
        </p>
        <Link href="/login">
          <Button variant="primary">Try Again</Button>
        </Link>
      </div>
    </main>
  );
}
