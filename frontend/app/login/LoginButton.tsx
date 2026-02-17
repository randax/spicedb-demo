"use client";

import { signIn } from "next-auth/react";
import Button from "@/components/ui/Button";

export default function LoginButton() {
  return (
    <Button
      variant="primary"
      className="w-full"
      onClick={() => signIn("zitadel", { callbackUrl: "/dashboard" })}
    >
      Sign in with Zitadel
    </Button>
  );
}
