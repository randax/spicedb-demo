"use client";

import { useState } from "react";
import { cn } from "@/lib/styles";
import SchemaEditor from "./SchemaEditor";
import RelationshipsTab from "./RelationshipsTab";
import AssertionsTab from "./AssertionsTab";
import VersionsTab from "./VersionsTab";
import ImportExportTab from "./ImportExportTab";
import PermissionTester from "./PermissionTester";
import {
  CodeBracketIcon,
  LinkIcon,
  ShieldCheckIcon,
  ClockIcon,
  ArrowsRightLeftIcon,
  ChevronUpIcon,
  ChevronDownIcon,
} from "@heroicons/react/24/outline";

const TABS = [
  { id: "schema", label: "Schema", icon: CodeBracketIcon },
  { id: "relationships", label: "Relationships", icon: LinkIcon },
  { id: "assertions", label: "Assertions", icon: ShieldCheckIcon },
  { id: "versions", label: "Versions", icon: ClockIcon },
  { id: "import-export", label: "Import/Export", icon: ArrowsRightLeftIcon },
] as const;

type TabId = (typeof TABS)[number]["id"];

export default function PlaygroundLayout() {
  const [activeTab, setActiveTab] = useState<TabId>("schema");
  const [bottomPanelOpen, setBottomPanelOpen] = useState(false);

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

      {/* Tab Navigation */}
      <div className="flex items-center gap-1 px-4 py-1 border-b border-[var(--color-border)] bg-[var(--color-surface)]">
        {TABS.map((tab) => (
          <button
            key={tab.id}
            onClick={() => setActiveTab(tab.id)}
            className={cn(
              "flex items-center gap-1.5 px-3 py-1.5 rounded-md text-sm font-medium transition-colors",
              activeTab === tab.id
                ? "bg-[var(--color-bg)] text-[var(--color-text)] shadow-sm"
                : "text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-[var(--color-bg)]"
            )}
          >
            <tab.icon className="h-4 w-4" />
            {tab.label}
          </button>
        ))}
      </div>

      {/* Main Content */}
      <div className="flex-1 overflow-hidden flex flex-col">
        <div className={cn("flex-1 overflow-auto", bottomPanelOpen ? "" : "")}>
          {activeTab === "schema" && <SchemaEditor />}
          {activeTab === "relationships" && <RelationshipsTab />}
          {activeTab === "assertions" && <AssertionsTab />}
          {activeTab === "versions" && <VersionsTab />}
          {activeTab === "import-export" && <ImportExportTab />}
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
