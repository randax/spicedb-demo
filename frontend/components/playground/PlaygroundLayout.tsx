"use client";

import { useState, useCallback, useRef, useEffect } from "react";
import { cn } from "@/lib/styles";
import SchemaEditor from "./SchemaEditor";
import RelationshipsTab from "./RelationshipsTab";
import AssertionsTab from "./AssertionsTab";
import VersionsTab from "./VersionsTab";
import ImportExportTab from "./ImportExportTab";
import PermissionTester from "./PermissionTester";
import {
  ShieldCheckIcon,
  ChevronUpIcon,
  ChevronDownIcon,
  ClockIcon,
  ArrowsRightLeftIcon,
} from "@heroicons/react/24/outline";

const SECONDARY_TABS = [
  { id: "assertions", label: "Assertions", icon: ShieldCheckIcon },
  { id: "versions", label: "Versions", icon: ClockIcon },
  { id: "import-export", label: "Import/Export", icon: ArrowsRightLeftIcon },
] as const;

type SecondaryTabId = (typeof SECONDARY_TABS)[number]["id"] | null;

const STORAGE_KEY = "playground-split-pane-width";

function getInitialWidth(): number {
  if (typeof window === "undefined") return 50;
  const stored = localStorage.getItem(STORAGE_KEY);
  if (stored) {
    const val = parseFloat(stored);
    if (!isNaN(val) && val >= 20 && val <= 80) return val;
  }
  return 50;
}

export default function PlaygroundLayout() {
  const [bottomPanelOpen, setBottomPanelOpen] = useState(false);
  const [secondaryTab, setSecondaryTab] = useState<SecondaryTabId>(null);
  const [leftWidth, setLeftWidth] = useState(getInitialWidth);
  const isDragging = useRef(false);
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, String(leftWidth));
  }, [leftWidth]);

  const handleMouseDown = useCallback((e: React.MouseEvent) => {
    e.preventDefault();
    isDragging.current = true;
    document.body.style.cursor = "col-resize";
    document.body.style.userSelect = "none";
  }, []);

  useEffect(() => {
    const handleMouseMove = (e: MouseEvent) => {
      if (!isDragging.current || !containerRef.current) return;
      const rect = containerRef.current.getBoundingClientRect();
      const pct = ((e.clientX - rect.left) / rect.width) * 100;
      setLeftWidth(Math.min(80, Math.max(20, pct)));
    };

    const handleMouseUp = () => {
      if (isDragging.current) {
        isDragging.current = false;
        document.body.style.cursor = "";
        document.body.style.userSelect = "";
      }
    };

    document.addEventListener("mousemove", handleMouseMove);
    document.addEventListener("mouseup", handleMouseUp);
    return () => {
      document.removeEventListener("mousemove", handleMouseMove);
      document.removeEventListener("mouseup", handleMouseUp);
    };
  }, []);

  const toggleSecondaryTab = (tabId: SecondaryTabId) => {
    setSecondaryTab((prev) => (prev === tabId ? null : tabId));
  };

  return (
    <div className="flex flex-col h-[calc(100vh-3.5rem)]">
      {/* Header */}
      <div className="flex items-center justify-between px-4 py-2 border-b border-[var(--color-border)] bg-[var(--color-surface)]">
        <div className="flex items-center gap-3">
          <h1 className="text-lg font-semibold">SpiceDB Playground</h1>
          <span className="text-xs text-[var(--color-text-muted)] bg-[var(--color-bg)] px-2 py-0.5 rounded">
            Interactive Schema Editor
          </span>
        </div>

        <div className="flex items-center gap-1">
          {SECONDARY_TABS.map((tab) => (
            <button
              key={tab.id}
              onClick={() => toggleSecondaryTab(tab.id)}
              className={cn(
                "flex items-center gap-1.5 px-3 py-1.5 rounded-md text-sm font-medium transition-colors",
                secondaryTab === tab.id
                  ? "bg-[var(--color-bg)] text-[var(--color-text)] shadow-sm"
                  : "text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-[var(--color-bg)]"
              )}
            >
              <tab.icon className="h-4 w-4" />
              {tab.label}
            </button>
          ))}

          <div className="w-px h-5 bg-[var(--color-border)] mx-1" />

          <button
            onClick={() => setBottomPanelOpen(!bottomPanelOpen)}
            className="flex items-center gap-1.5 px-3 py-1.5 text-sm rounded-md border border-[var(--color-border)] hover:bg-[var(--color-bg)] transition-colors"
          >
            <ShieldCheckIcon className="h-4 w-4" />
            Permission Tester
            {bottomPanelOpen ? (
              <ChevronDownIcon className="h-3 w-3" />
            ) : (
              <ChevronUpIcon className="h-3 w-3" />
            )}
          </button>
        </div>
      </div>

      {/* Secondary Tab Content */}
      {secondaryTab && (
        <div className="border-b border-[var(--color-border)] h-72 flex-shrink-0 overflow-hidden">
          {secondaryTab === "assertions" && <AssertionsTab />}
          {secondaryTab === "versions" && <VersionsTab />}
          {secondaryTab === "import-export" && <ImportExportTab />}
        </div>
      )}

      {/* Main Content - Split Pane */}
      <div ref={containerRef} className="flex-1 overflow-hidden flex flex-col">
        <div className="flex-1 flex overflow-hidden">
          {/* Left Pane - Schema Editor */}
          <div
            className="overflow-hidden flex-shrink-0"
            style={{ width: `${leftWidth}%` }}
          >
            <SchemaEditor />
          </div>

          {/* Resize Handle */}
          <div
            onMouseDown={handleMouseDown}
            className="w-1 flex-shrink-0 bg-[var(--color-border)] hover:bg-primary-400 cursor-col-resize transition-colors relative group"
          >
            <div className="absolute inset-y-0 -left-1 -right-1 group-hover:bg-primary-400/20" />
          </div>

          {/* Right Pane - Relationships Explorer */}
          <div className="flex-1 overflow-hidden">
            <RelationshipsTab />
          </div>
        </div>

        {/* Bottom Panel - Permission Tester */}
        {bottomPanelOpen && (
          <div className="border-t border-[var(--color-border)] h-72 flex-shrink-0">
            <PermissionTester />
          </div>
        )}
      </div>
    </div>
  );
}
