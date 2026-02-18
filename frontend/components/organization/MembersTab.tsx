"use client";

import { useMemo, useState } from "react";
import type { OrganizationMemberResponse, OrganizationRole } from "@/types/api";
import { useApiClient } from "@/lib/use-api-client";
import Avatar from "@/components/ui/Avatar";
import Button from "@/components/ui/Button";
import Select from "@/components/ui/Select";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import RelationshipGraphModal from "@/components/debug/RelationshipGraphModal";
import InviteMemberModal from "./InviteMemberModal";
import { PlusIcon, TrashIcon } from "@heroicons/react/24/outline";
import { mapOrganizationRole } from "@/lib/permission-preview-mapping";
import type { GraphPreviewSubject } from "@/lib/relationship-graph-preview";
import toast from "react-hot-toast";

interface MembersTabProps {
  members: OrganizationMemberResponse[];
  organizationId: string;
}

interface PreviewConfig {
  subject: GraphPreviewSubject;
  summary: string;
}

function formatMemberSubject(member: OrganizationMemberResponse): GraphPreviewSubject {
  const label = member.displayName
    ? `${member.displayName} (@${member.username})`
    : `@${member.username}`;
  return { type: "user", id: member.userId, label };
}

export default function MembersTab({ members: initialMembers, organizationId }: MembersTabProps) {
  const api = useApiClient();
  const [members, setMembers] = useState(initialMembers);
  const [draftRoles, setDraftRoles] = useState<Record<string, OrganizationRole>>(
    Object.fromEntries(initialMembers.map((member) => [member.userId, member.role]))
  );
  const [inviteOpen, setInviteOpen] = useState(false);
  const [removingUser, setRemovingUser] = useState<OrganizationMemberResponse | null>(null);
  const [loadingRemove, setLoadingRemove] = useState(false);
  const [savingUserId, setSavingUserId] = useState<string | null>(null);
  const [previewConfig, setPreviewConfig] = useState<PreviewConfig | null>(null);

  const memberMap = useMemo(() => {
    return new Map(members.map((member) => [member.userId, member]));
  }, [members]);

  const openPreview = (subject: GraphPreviewSubject, summary: string) => {
    setPreviewConfig({ subject, summary });
  };

  const previewRoleChange = (member: OrganizationMemberResponse) => {
    const currentRole = member.role;
    const nextRole = draftRoles[member.userId] || member.role;

    if (nextRole === currentRole) {
      toast.error("Select a different role to preview.");
      return;
    }

    const nextMapping = mapOrganizationRole(nextRole);
    openPreview(formatMemberSubject(member), nextMapping.summary);
  };

  const saveRoleChange = async (member: OrganizationMemberResponse) => {
    const nextRole = draftRoles[member.userId] || member.role;
    if (nextRole === member.role) return;

    setSavingUserId(member.userId);
    try {
      await api.patch(`/organizations/${organizationId}/members/${member.userId}`, { role: nextRole });
      setMembers((prev) =>
        prev.map((entry) => (entry.userId === member.userId ? { ...entry, role: nextRole } : entry))
      );
      toast.success("Role updated");
      openPreview(formatMemberSubject(member), mapOrganizationRole(nextRole).summary);
    } catch {
      toast.error("Failed to update role");
    } finally {
      setSavingUserId(null);
    }
  };

  const previewRemove = (member: OrganizationMemberResponse) => {
    const mapping = mapOrganizationRole(member.role);
    openPreview(formatMemberSubject(member), mapping.summary);
  };

  const handleRemove = async () => {
    if (!removingUser) return;
    const removedUser = removingUser;
    setLoadingRemove(true);
    try {
      await api.delete(`/organizations/${organizationId}/members/${removedUser.userId}`);
      setMembers((prev) => prev.filter((member) => member.userId !== removedUser.userId));
      setDraftRoles((prev) => {
        const next = { ...prev };
        delete next[removedUser.userId];
        return next;
      });
      toast.success("Member removed");
      openPreview(formatMemberSubject(removedUser), mapOrganizationRole(removedUser.role).summary);
    } catch {
      toast.error("Failed to remove member");
    } finally {
      setLoadingRemove(false);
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
        {members.map((member) => {
          const currentRole = member.role;
          const draftRole = draftRoles[member.userId] || member.role;
          const dirty = draftRole !== currentRole;

          return (
            <div key={member.userId} className="flex items-center gap-3 px-4 py-3">
              <Avatar name={member.displayName || member.username} size="md" />
              <div className="flex-1 min-w-0">
                <div className="text-sm font-medium">{member.displayName || member.username}</div>
                <div className="text-xs text-[var(--color-text-muted)]">{member.email}</div>
              </div>
              <Select
                value={draftRole}
                onChange={(e) =>
                  setDraftRoles((prev) => ({
                    ...prev,
                    [member.userId]: e.target.value as OrganizationRole,
                  }))}
                className="w-32"
              >
                <option value="OWNER">Owner</option>
                <option value="ADMIN">Admin</option>
                <option value="MEMBER">Member</option>
                <option value="BILLING">Billing</option>
              </Select>
              <Button
                variant="secondary"
                size="sm"
                onClick={() => previewRoleChange(member)}
                disabled={!dirty}
              >
                Preview
              </Button>
              <Button
                variant="primary"
                size="sm"
                onClick={() => saveRoleChange(member)}
                loading={savingUserId === member.userId}
                disabled={!dirty}
              >
                Save
              </Button>
              <Button
                variant="secondary"
                size="sm"
                onClick={() => previewRemove(member)}
              >
                Remove Preview
              </Button>
              <button
                onClick={() => setRemovingUser(memberMap.get(member.userId) || member)}
                className="p-1.5 rounded text-[var(--color-text-muted)] hover:text-danger-600 hover:bg-danger-50"
                aria-label="Remove member"
              >
                <TrashIcon className="h-4 w-4" />
              </button>
            </div>
          );
        })}
      </div>

      <InviteMemberModal
        open={inviteOpen}
        onClose={() => setInviteOpen(false)}
        organizationId={organizationId}
        onInvited={(newMembers) => {
          setMembers((prev) => [...prev, ...newMembers]);
          setDraftRoles((prev) => ({
            ...prev,
            ...Object.fromEntries(newMembers.map((member) => [member.userId, member.role])),
          }));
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
        loading={loadingRemove}
      />

      {previewConfig && (
        <RelationshipGraphModal
          open={!!previewConfig}
          onClose={() => setPreviewConfig(null)}
          resourceType="organization"
          resourceId={organizationId}
          resourceName={`organization/${organizationId}`}
          subject={previewConfig.subject}
          summary={previewConfig.summary}
        />
      )}
    </div>
  );
}
