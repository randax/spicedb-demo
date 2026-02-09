import type { Metadata } from "next";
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
      <body>{children}</body>
    </html>
  );
}
