"use client";

import { useState } from "react";
import Tabs from "@/components/ui/Tabs";
import CodeTab from "./CodeTab";
import PullRequestsTab from "./PullRequestsTab";
import CommitsTab from "./CommitsTab";
import BranchesTab from "./BranchesTab";
import SettingsTab from "./SettingsTab";
import type { RepositoryResponse, BranchResponse, FileTreeNode } from "@/types/api";
import {
  CodeBracketIcon,
  ArrowsRightLeftIcon,
  ClockIcon,
  TagIcon,
  Cog6ToothIcon,
} from "@heroicons/react/24/outline";

interface RepositoryTabsProps {
  repository: RepositoryResponse;
  branches: BranchResponse[];
  files: FileTreeNode[];
}

export default function RepositoryTabs({ repository, branches, files }: RepositoryTabsProps) {
  const [activeTab, setActiveTab] = useState("code");

  const tabs = [
    { id: "code", label: "Code", icon: <CodeBracketIcon className="h-4 w-4" /> },
    { id: "pulls", label: "Pull requests", icon: <ArrowsRightLeftIcon className="h-4 w-4" /> },
    { id: "commits", label: "Commits", icon: <ClockIcon className="h-4 w-4" /> },
    { id: "branches", label: "Branches", count: branches.length, icon: <TagIcon className="h-4 w-4" /> },
    { id: "settings", label: "Settings", icon: <Cog6ToothIcon className="h-4 w-4" /> },
  ];

  return (
    <div>
      <Tabs tabs={tabs} activeTab={activeTab} onChange={setActiveTab} variant="underline" size="sm" />
      <div className="mt-4">
        {activeTab === "code" && <CodeTab repository={repository} files={files} branches={branches} />}
        {activeTab === "pulls" && <PullRequestsTab repository={repository} />}
        {activeTab === "commits" && <CommitsTab repositoryId={repository.id} />}
        {activeTab === "branches" && <BranchesTab repositoryId={repository.id} branches={branches} />}
        {activeTab === "settings" && <SettingsTab repository={repository} />}
      </div>
    </div>
  );
}
