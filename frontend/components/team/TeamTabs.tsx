"use client";

import { useState } from "react";
import Tabs from "@/components/ui/Tabs";
import MembersTab from "./MembersTab";
import RepositoriesTab from "./RepositoriesTab";
import SettingsTab from "./SettingsTab";
import type { TeamResponse, TeamMemberResponse } from "@/types/api";
import { UsersIcon, FolderIcon, Cog6ToothIcon } from "@heroicons/react/24/outline";

interface TeamTabsProps {
  team: TeamResponse;
  members: TeamMemberResponse[];
}

export default function TeamTabs({ team, members }: TeamTabsProps) {
  const [activeTab, setActiveTab] = useState("members");

  const tabs = [
    { id: "members", label: "Members", count: members.length, icon: <UsersIcon className="h-4 w-4" /> },
    { id: "repositories", label: "Repositories", icon: <FolderIcon className="h-4 w-4" /> },
    { id: "settings", label: "Settings", icon: <Cog6ToothIcon className="h-4 w-4" /> },
  ];

  return (
    <div>
      <Tabs tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />
      <div className="mt-6">
        {activeTab === "members" && <MembersTab members={members} teamId={team.id} />}
        {activeTab === "repositories" && <RepositoriesTab teamId={team.id} />}
        {activeTab === "settings" && <SettingsTab team={team} />}
      </div>
    </div>
  );
}
