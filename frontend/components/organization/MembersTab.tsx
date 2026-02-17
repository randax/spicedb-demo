"use client";

import { useState } from "react";
import type { OrganizationMemberResponse, OrganizationRole } from "@/types/api";
import { useApiClient } from "@/lib/use-api-client";
import Avatar from "@/components/ui/Avatar";
import Badge from "@/components/ui/Badge";
import Button from "@/components/ui/Button";
import Select from "@/components/ui/Select";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import InviteMemberModal from "./InviteMemberModal";
import { roleColors } from "@/lib/styles";
import { PlusIcon, TrashIcon } from "@heroicons/react/24/outline";
import toast from "react-hot-toast";

interface MembersTabProps {
  members: OrganizationMemberResponse[];
  organizationId: string;
}

export default function MembersTab({ members: initialMembers, organizationId }: MembersTabProps) {
  const api = useApiClient();
  const [members, setMembers] = useState(initialMembers);
  const [inviteOpen, setInviteOpen] = useState(false);
  const [removingUser, setRemovingUser] = useState<OrganizationMemberResponse | null>(null);
  const [loading, setLoading] = useState(false);

  const handleRoleChange = async (userId: string, role: OrganizationRole) => {
    try {
      await api.patch(`/organizations/${organizationId}/members/${userId}`, { role });
      setMembers((prev) =>
        prev.map((m) => (m.userId === userId ? { ...m, role } : m))
      );
      toast.success("Role updated");
    } catch {
      toast.error("Failed to update role");
    }
  };

  const handleRemove = async () => {
    if (!removingUser) return;
    setLoading(true);
    try {
      await api.delete(`/organizations/${organizationId}/members/${removingUser.userId}`);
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
        <Button variant="primary" size="sm" onClick={() => setInviteOpen(true)}>
          <PlusIcon className="h-4 w-4" />
          Invite Member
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
            <Select
              value={member.role}
              onChange={(e) => handleRoleChange(member.userId, e.target.value as OrganizationRole)}
              className="w-32"
            >
              <option value="OWNER">Owner</option>
              <option value="ADMIN">Admin</option>
              <option value="MEMBER">Member</option>
              <option value="BILLING">Billing</option>
            </Select>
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

      <InviteMemberModal
        open={inviteOpen}
        onClose={() => setInviteOpen(false)}
        organizationId={organizationId}
        onInvited={(newMembers) => {
          setMembers((prev) => [...prev, ...newMembers]);
          setInviteOpen(false);
        }}
      />

      <ConfirmDialog
        open={!!removingUser}
        onClose={() => setRemovingUser(null)}
        onConfirm={handleRemove}
        title="Remove Member"
        message={`Are you sure you want to remove ${removingUser?.displayName || removingUser?.username} from the organization?`}
        confirmLabel="Remove"
        danger
        loading={loading}
      />
    </div>
  );
}
