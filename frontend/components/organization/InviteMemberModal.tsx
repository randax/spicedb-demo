"use client";

import { useEffect, useMemo, useState } from "react";
import { useApiClient } from "@/lib/use-api-client";
import type { OrganizationMemberResponse, OrganizationRole, UserResponse } from "@/types/api";
import Modal from "@/components/ui/Modal";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Select from "@/components/ui/Select";
import FormField from "@/components/ui/FormField";
import RelationshipGraphModal from "@/components/debug/RelationshipGraphModal";
import { mapOrganizationRole } from "@/lib/permission-preview-mapping";
import type { GraphPreviewSubject } from "@/lib/relationship-graph-preview";
import toast from "react-hot-toast";

interface InviteMemberModalProps {
  open: boolean;
  onClose: () => void;
  organizationId: string;
  onInvited: (members: OrganizationMemberResponse[]) => void;
}

interface PreviewConfig {
  subject: GraphPreviewSubject;
  summary: string;
}

function formatSubject(user: UserResponse): GraphPreviewSubject {
  const label = user.displayName ? `${user.displayName} (@${user.username})` : `@${user.username}`;
  return { type: "user", id: user.id, label };
}

export default function InviteMemberModal({
  open,
  onClose,
  organizationId,
  onInvited,
}: InviteMemberModalProps) {
  const api = useApiClient();
  const [searchQuery, setSearchQuery] = useState("");
  const [searchResults, setSearchResults] = useState<UserResponse[]>([]);
  const [selectedUsers, setSelectedUsers] = useState<UserResponse[]>([]);
  const [previewUserId, setPreviewUserId] = useState<string>("");
  const [role, setRole] = useState<OrganizationRole>("MEMBER");
  const [loading, setLoading] = useState(false);
  const [searching, setSearching] = useState(false);
  const [previewConfig, setPreviewConfig] = useState<PreviewConfig | null>(null);

  const previewUser = useMemo(() => {
    return selectedUsers.find((user) => user.id === previewUserId) || selectedUsers[0] || null;
  }, [selectedUsers, previewUserId]);

  useEffect(() => {
    if (!previewUser && previewUserId) {
      setPreviewUserId("");
    } else if (!previewUserId && selectedUsers.length > 0) {
      setPreviewUserId(selectedUsers[0].id);
    }
  }, [previewUser, previewUserId, selectedUsers]);

  const handleSearch = async (query: string) => {
    setSearchQuery(query);
    if (query.length < 2) {
      setSearchResults([]);
      return;
    }

    setSearching(true);
    try {
      const res = await api.get<{ users: UserResponse[] }>(`/users?q=${encodeURIComponent(query)}`);
      setSearchResults(res.data.users.filter((u) => !selectedUsers.find((s) => s.id === u.id)));
    } catch {
      // Ignore search errors
    } finally {
      setSearching(false);
    }
  };

  const openPreview = (subject: GraphPreviewSubject, summary: string) => {
    setPreviewConfig({ subject, summary });
  };

  const handlePrePreview = () => {
    if (!previewUser) {
      toast.error("Select at least one user to preview.");
      return;
    }
    const mapping = mapOrganizationRole(role);
    openPreview(formatSubject(previewUser), mapping.summary);
  };

  const handleSubmit = async () => {
    if (selectedUsers.length === 0) return;

    const postPreviewUser = previewUser;
    const mapping = mapOrganizationRole(role);

    setLoading(true);
    try {
      const res = await api.post<OrganizationMemberResponse[]>(
        `/organizations/${organizationId}/members`,
        { userIds: selectedUsers.map((u) => u.id), role }
      );
      onInvited(res.data);
      toast.success(`Invited ${selectedUsers.length} member(s)`);
      setSelectedUsers([]);
      setSearchQuery("");
      setPreviewUserId("");
      if (postPreviewUser) {
        openPreview(formatSubject(postPreviewUser), mapping.summary);
      }
    } catch {
      toast.error("Failed to invite members");
    } finally {
      setLoading(false);
    }
  };

  return (
    <>
      <Modal open={open} onClose={onClose} title="Invite Members" size="md">
        <div className="space-y-4">
          <FormField label="Search users">
            <Input
              placeholder="Search by username or email..."
              value={searchQuery}
              onChange={(e) => handleSearch(e.target.value)}
            />
            {searchResults.length > 0 && (
              <div className="mt-1 card max-h-40 overflow-y-auto divide-y divide-[var(--color-border)]">
                {searchResults.map((user) => (
                  <button
                    key={user.id}
                    onClick={() => {
                      setSelectedUsers((prev) => [...prev, user]);
                      setSearchResults((prev) => prev.filter((u) => u.id !== user.id));
                      setSearchQuery("");
                    }}
                    className="flex items-center gap-2 w-full px-3 py-2 text-sm hover:bg-[var(--color-surface)]"
                  >
                    <span className="font-medium">{user.username}</span>
                    <span className="text-[var(--color-text-muted)]">{user.email}</span>
                  </button>
                ))}
              </div>
            )}
            {searching && (
              <p className="mt-1 text-xs text-[var(--color-text-muted)]">Searching...</p>
            )}
          </FormField>

          {selectedUsers.length > 0 && (
            <>
              <div className="flex flex-wrap gap-1.5">
                {selectedUsers.map((user) => (
                  <span
                    key={user.id}
                    className="inline-flex items-center gap-1 bg-primary-50 text-primary-700 px-2 py-1 rounded text-xs"
                  >
                    {user.username}
                    <button
                      onClick={() => setSelectedUsers((prev) => prev.filter((u) => u.id !== user.id))}
                      className="hover:text-primary-900"
                    >
                      &times;
                    </button>
                  </span>
                ))}
              </div>

              <FormField label="Preview user">
                <Select value={previewUser?.id || ""} onChange={(e) => setPreviewUserId(e.target.value)}>
                  {selectedUsers.map((user) => (
                    <option key={user.id} value={user.id}>
                      {user.displayName ? `${user.displayName} (@${user.username})` : `@${user.username}`}
                    </option>
                  ))}
                </Select>
              </FormField>
            </>
          )}

          <FormField label="Role">
            <Select value={role} onChange={(e) => setRole(e.target.value as OrganizationRole)}>
              <option value="MEMBER">Member</option>
              <option value="ADMIN">Admin</option>
              <option value="OWNER">Owner</option>
              <option value="BILLING">Billing</option>
            </Select>
          </FormField>

          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={onClose}>Cancel</Button>
            <Button
              variant="secondary"
              onClick={handlePrePreview}
              disabled={!previewUser}
            >
              Preview
            </Button>
            <Button
              variant="primary"
              onClick={handleSubmit}
              loading={loading}
              disabled={selectedUsers.length === 0}
            >
              Invite {selectedUsers.length > 0 ? `(${selectedUsers.length})` : ""}
            </Button>
          </div>
        </div>
      </Modal>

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
    </>
  );
}
