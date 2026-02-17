"use client";

import { signIn } from "next-auth/react";

export default function LoginButton() {
  return (
    <button
      onClick={() => signIn("zitadel", { callbackUrl: "/dashboard" })}
      className="w-full btn-primary py-2.5 text-sm font-medium rounded-md"
    >
      Sign in with Zitadel
    </button>
  );
}
