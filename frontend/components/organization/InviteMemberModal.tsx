"use client";

import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { inviteMemberSchema, type InviteMemberFormData } from "@/lib/validators";
import { useApiClient } from "@/lib/use-api-client";
import type { OrganizationMemberResponse, OrganizationRole, UserResponse } from "@/types/api";
import Modal from "@/components/ui/Modal";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Select from "@/components/ui/Select";
import FormField from "@/components/ui/FormField";
import toast from "react-hot-toast";

// Narrow zod schema for invitation form
const formSchema = inviteMemberSchema;

interface InviteMemberFormData {
  userIds: string[];
  role: OrganizationRole;
}

interface InviteMemberModalProps {
  open: boolean;
  onClose: () => void;
  organizationId: string;
  onInvited: (members: OrganizationMemberResponse[]) => void;
}

export default function InviteMemberModal({ open, onClose, organizationId, onInvited }: InviteMemberModalProps) {
  const api = useApiClient();
  const [searchQuery, setSearchQuery] = useState("");
  const [searchResults, setSearchResults] = useState<UserResponse[]>([]);
  const [selectedUsers, setSelectedUsers] = useState<UserResponse[]>([]);
  const [role, setRole] = useState<OrganizationRole>("MEMBER");
  const [loading, setLoading] = useState(false);
  const [searching, setSearching] = useState(false);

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

  const handleSubmit = async () => {
    if (selectedUsers.length === 0) return;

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
    } catch {
      toast.error("Failed to invite members");
    } finally {
      setLoading(false);
    }
  };

  return (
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
        </FormField>

        {selectedUsers.length > 0 && (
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
  );
}
