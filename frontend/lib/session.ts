import { redirect } from "next/navigation";
import { auth } from "./auth";

export async function getServerSession() {
  return await auth();
}

export async function requireAuth() {
  const session = await auth();
  if (!session?.user) {
    redirect("/login");
  }
  return session;
}

export async function getAccessToken(): Promise<string | null> {
  const session = await auth();
  if (!session) return null;
  return (session as Record<string, unknown>).accessToken as string | null;
}

export async function getCurrentUserId(): Promise<string | null> {
  const session = await auth();
  return session?.user?.id ?? null;
}
