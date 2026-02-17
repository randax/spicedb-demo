"use client";

import { useState } from "react";
import type { TeamMemberResponse } from "@/types/api";
import { useApiClient } from "@/lib/use-api-client";
import Avatar from "@/components/ui/Avatar";
import Button from "@/components/ui/Button";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import AddMemberModal from "./AddMemberModal";
import { PlusIcon, TrashIcon } from "@heroicons/react/24/outline";
import toast from "react-hot-toast";

interface MembersTabProps {
  members: TeamMemberResponse[];
  teamId: string;
}

export default function MembersTab({ members: initialMembers, teamId }: MembersTabProps) {
  const api = useApiClient();
  const [members, setMembers] = useState(initialMembers);
  const [addOpen, setAddOpen] = useState(false);
  const [removingUser, setRemovingUser] = useState<TeamMemberResponse | null>(null);
  const [loading, setLoading] = useState(false);

  const handleRemove = async () => {
    if (!removingUser) return;
    setLoading(true);
    try {
      await api.delete(`/teams/${teamId}/members/${removingUser.userId}`);
      setMembers((prev) => prev.filter((m) => m.userId !== removingUser.userId));
      toast.success("Member removed");
    } catch {
      toast.error("Failed to remove member");
    } finally {
      setLoading(false);
      setRemovingUser(null);
    }
  };

  return (
    <div>
      <div className="flex justify-end mb-4">
        <Button variant="primary" size="sm" onClick={() => setAddOpen(true)}>
          <PlusIcon className="h-4 w-4" />
          Add Member
        </Button>
      </div>

      <div className="card divide-y divide-[var(--color-border)]">
        {members.map((member) => (
          <div key={member.userId} className="flex items-center gap-3 px-4 py-3">
            <Avatar name={member.displayName || member.username} size="md" />
            <div className="flex-1 min-w-0">
              <div className="text-sm font-medium">{member.displayName || member.username}</div>
              <div className="text-xs text-[var(--color-text-muted)]">{member.email}</div>
            </div>
            <button
              onClick={() => setRemovingUser(member)}
              className="p-1.5 rounded text-[var(--color-text-muted)] hover:text-danger-600 hover:bg-danger-50"
              aria-label="Remove member"
            >
              <TrashIcon className="h-4 w-4" />
            </button>
          </div>
        ))}
      </div>

      <AddMemberModal
        open={addOpen}
        onClose={() => setAddOpen(false)}
        teamId={teamId}
        onAdded={(newMembers) => {
          setMembers((prev) => [...prev, ...newMembers]);
          setAddOpen(false);
        }}
      />

      <ConfirmDialog
        open={!!removingUser}
        onClose={() => setRemovingUser(null)}
        onConfirm={handleRemove}
        title="Remove Member"
        message={`Remove ${removingUser?.displayName || removingUser?.username} from this team?`}
        confirmLabel="Remove"
        danger
        loading={loading}
      />
    </div>
  );
}
