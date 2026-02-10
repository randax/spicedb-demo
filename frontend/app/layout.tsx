import type { Metadata } from "next";
import { SessionProvider } from "next-auth/react";
import { DebugProvider } from "@/lib/debug-context";
import { TourProvider } from "@/components/TourProvider";
import { InteractiveTour } from "@/components/InteractiveTour";
import ToastContainer from "@/components/ui/Toast";
import "./globals.css";

export const metadata: Metadata = {
  title: "Gitty - GitHub Clone Demo",
  description: "A GitHub clone demonstrating SpiceDB authorization patterns",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en">
      <body>
        <SessionProvider>
          <DebugProvider>
            <TourProvider>
              {children}
              <InteractiveTour />
              <ToastContainer />
            </TourProvider>
          </DebugProvider>
        </SessionProvider>
      </body>
    </html>
  );
}
