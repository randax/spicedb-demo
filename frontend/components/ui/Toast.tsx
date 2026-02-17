"use client";

import { Toaster } from "react-hot-toast";

export default function ToastContainer() {
  return (
    <Toaster
      position="bottom-right"
      toastOptions={{
        duration: 4000,
        style: {
          background: "var(--color-bg)",
          color: "var(--color-text)",
          border: "1px solid var(--color-border)",
          borderRadius: "6px",
          fontSize: "14px",
        },
        success: {
          iconTheme: {
            primary: "#16a34a",
            secondary: "white",
          },
        },
        error: {
          iconTheme: {
            primary: "#dc2626",
            secondary: "white",
          },
        },
      }}
    />
  );
}
