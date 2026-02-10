"use client";

import { createContext, useContext, useState, useCallback, type ReactNode } from "react";
import type { DebugInfo } from "@/types/api";

interface DebugContextType {
  enabled: boolean;
  toggleDebug: () => void;
  checks: DebugInfo[];
  addCheck: (info: DebugInfo) => void;
  clearChecks: () => void;
  panelOpen: boolean;
  setPanelOpen: (open: boolean) => void;
}

const DebugContext = createContext<DebugContextType | undefined>(undefined);

export function DebugProvider({ children }: { children: ReactNode }) {
  const [enabled, setEnabled] = useState(true);
  const [checks, setChecks] = useState<DebugInfo[]>([]);
  const [panelOpen, setPanelOpen] = useState(false);

  const toggleDebug = useCallback(() => {
    setEnabled((prev) => !prev);
  }, []);

  const addCheck = useCallback((info: DebugInfo) => {
    setChecks((prev) => [info, ...prev].slice(0, 50)); // Keep last 50 checks
  }, []);

  const clearChecks = useCallback(() => {
    setChecks([]);
  }, []);

  return (
    <DebugContext.Provider
      value={{ enabled, toggleDebug, checks, addCheck, clearChecks, panelOpen, setPanelOpen }}
    >
      {children}
    </DebugContext.Provider>
  );
}

export function useDebug() {
  const context = useContext(DebugContext);
  if (context === undefined) {
    throw new Error("useDebug must be used within a DebugProvider");
  }
  return context;
}
