"use client";

import { useState } from "react";
import Tabs from "@/components/ui/Tabs";
import ConversationTab from "./ConversationTab";
import FilesChangedTab from "./FilesChangedTab";
import ChecksTab from "./ChecksTab";
import type { PullRequestResponse, ReviewResponse, BranchProtectionResponse } from "@/types/api";
import { ChatBubbleLeftRightIcon, DocumentDuplicateIcon, CheckCircleIcon } from "@heroicons/react/24/outline";

interface PRTabsProps {
  pullRequest: PullRequestResponse;
  reviews: ReviewResponse[];
  protectionRules: BranchProtectionResponse[];
}

export default function PRTabs({ pullRequest, reviews, protectionRules }: PRTabsProps) {
  const [activeTab, setActiveTab] = useState("conversation");

  const tabs = [
    { id: "conversation", label: "Conversation", count: reviews.length, icon: <ChatBubbleLeftRightIcon className="h-4 w-4" /> },
    { id: "files", label: "Files Changed", icon: <DocumentDuplicateIcon className="h-4 w-4" /> },
    { id: "checks", label: "Checks", icon: <CheckCircleIcon className="h-4 w-4" /> },
  ];

  return (
    <div>
      <Tabs tabs={tabs} activeTab={activeTab} onChange={setActiveTab} />
      <div className="mt-6">
        {activeTab === "conversation" && (
          <ConversationTab
            pullRequest={pullRequest}
            reviews={reviews}
            protectionRules={protectionRules}
          />
        )}
        {activeTab === "files" && <FilesChangedTab pullRequest={pullRequest} />}
        {activeTab === "checks" && <ChecksTab />}
      </div>
    </div>
  );
}
