"use client";

import { SessionProvider } from "next-auth/react";
import { DebugProvider } from "@/lib/debug-context";
import { TourProvider } from "@/components/TourProvider";
import { InteractiveTour } from "@/components/InteractiveTour";
import ToastContainer from "@/components/ui/Toast";

interface ProvidersProps {
  children: React.ReactNode;
}

export default function Providers({ children }: ProvidersProps) {
  return (
    <SessionProvider>
      <DebugProvider>
        <TourProvider>
          {children}
          <InteractiveTour />
          <ToastContainer />
        </TourProvider>
      </DebugProvider>
    </SessionProvider>
  );
}
