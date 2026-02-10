import { redirect } from "next/navigation";
import { auth, signIn } from "@/lib/auth";
import { CodeBracketIcon } from "@heroicons/react/24/outline";

export default async function LoginPage() {
  const session = await auth();

  if (session?.user) {
    redirect("/dashboard");
  }

  return (
    <main className="flex min-h-screen flex-col items-center justify-center p-8 bg-[var(--color-surface)]">
      <div className="w-full max-w-sm">
        <div className="text-center mb-8">
          <CodeBracketIcon className="h-12 w-12 text-primary-600 mx-auto mb-4" />
          <h1 className="text-2xl font-bold">Sign in to Gitty</h1>
          <p className="text-sm text-[var(--color-text-muted)] mt-2">
            A GitHub clone demonstrating SpiceDB authorization
          </p>
        </div>

        <div className="card p-6">
          <form
            action={async () => {
              "use server";
              await signIn("zitadel", { redirectTo: "/dashboard" });
            }}
          >
            <button
              type="submit"
              className="w-full btn-primary py-2.5 text-sm font-medium rounded-md"
            >
              Sign in with Zitadel
            </button>
          </form>

          <div className="mt-4 text-center">
            <p className="text-xs text-[var(--color-text-muted)]">
              This demo uses Zitadel for OAuth2/OIDC authentication
              and SpiceDB for fine-grained authorization.
            </p>
          </div>
        </div>
      </div>
    </main>
  );
}
