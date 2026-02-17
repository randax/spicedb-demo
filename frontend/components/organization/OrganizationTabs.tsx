"use client";

import { useState } from "react";
import Tabs from "@/components/ui/Tabs";
import RepositoriesTab from "./RepositoriesTab";
import TeamsTab from "./TeamsTab";
import MembersTab from "./MembersTab";
import SettingsTab from "./SettingsTab";
import type {
  OrganizationResponse,
  OrganizationMemberResponse,
  TeamResponse,
  RepositoryResponse,
} from "@/types/api";
import {
  FolderIcon,
  UserGroupIcon,
  UsersIcon,
  Cog6ToothIcon,
} from "@heroicons/react/24/outline";

interface OrganizationTabsProps {
  organization: OrganizationResponse;
  members: OrganizationMemberResponse[];
  teams: TeamResponse[];
  repositories: RepositoryResponse[];
}

export default function OrganizationTabs({
  organization,
  members,
  teams,
  repositories,
}: OrganizationTabsProps) {
  const [activeTab, setActiveTab] = useState("repositories");

  const tabs = [
    { id: "repositories", label: "Repositories", count: repositories.length, icon: <FolderIcon className="h-4 w-4" /> },
    { id: "teams", label: "Teams", count: teams.length, icon: <UserGroupIcon className="h-4 w-4" /> },
    { id: "members", label: "Members", count: members.length, icon: <UsersIcon className="h-4 w-4" /> },
    { id: "settings", label: "Settings", icon: <Cog6ToothIcon className="h-4 w-4" /> },
  ];

  return (
    <div>
      <Tabs tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />
      <div className="mt-6">
        {activeTab === "repositories" && (
          <RepositoriesTab repositories={repositories} organizationId={organization.id} />
        )}
        {activeTab === "teams" && (
          <TeamsTab teams={teams} organizationId={organization.id} />
        )}
        {activeTab === "members" && (
          <MembersTab members={members} organizationId={organization.id} />
        )}
        {activeTab === "settings" && (
          <SettingsTab organization={organization} />
        )}
      </div>
    </div>
  );
}
