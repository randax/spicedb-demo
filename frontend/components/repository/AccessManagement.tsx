"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useApiClient } from "@/lib/use-api-client";
import { ApiError } from "@/lib/api-client";
import type {
  AccessLevel,
  GrantTeamAccessRequest,
  GrantUserAccessRequest,
  RepositoryAccessResponse,
  RepositoryTeamCandidateResponse,
  UserResponse,
  UserSearchResponse,
} from "@/types/api";
import Section from "@/components/ui/Section";
import Card from "@/components/ui/Card";
import Badge from "@/components/ui/Badge";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Select from "@/components/ui/Select";
import LoadingSpinner from "@/components/ui/LoadingSpinner";
import { TrashIcon, UserGroupIcon, UserIcon } from "@heroicons/react/24/outline";
import toast from "react-hot-toast";

interface AccessManagementProps {
  repositoryId: string;
}

function getErrorMessage(error: unknown, fallback: string) {
  if (error instanceof ApiError) {
    const message = typeof error.body?.message === "string" ? error.body.message : undefined;
    return message || error.message || fallback;
  }
  return fallback;
}

export default function AccessManagement({ repositoryId }: AccessManagementProps) {
  const { get, post, delete: apiDelete } = useApiClient();
  const [accesses, setAccesses] = useState<RepositoryAccessResponse[]>([]);
  const [loadingAccesses, setLoadingAccesses] = useState(true);

  const [teamCandidates, setTeamCandidates] = useState<RepositoryTeamCandidateResponse[]>([]);
  const [loadingTeams, setLoadingTeams] = useState(true);

  const [userQuery, setUserQuery] = useState("");
  const [searchingUsers, setSearchingUsers] = useState(false);
  const [userResults, setUserResults] = useState<UserResponse[]>([]);
  const [selectedUser, setSelectedUser] = useState<UserResponse | null>(null);
  const [userAccessLevel, setUserAccessLevel] = useState<AccessLevel>("READ");
  const [addingUser, setAddingUser] = useState(false);

  const [teamQuery, setTeamQuery] = useState("");
  const [selectedTeam, setSelectedTeam] = useState<RepositoryTeamCandidateResponse | null>(null);
  const [teamAccessLevel, setTeamAccessLevel] = useState<AccessLevel>("READ");
  const [addingTeam, setAddingTeam] = useState(false);
  const [removingKey, setRemovingKey] = useState<string | null>(null);

  const loadAccesses = useCallback(async () => {
    setLoadingAccesses(true);
    try {
      const res = await get<RepositoryAccessResponse[]>(`/repositories/${repositoryId}/access`);
      setAccesses(res.data);
    } catch (error) {
      toast.error(getErrorMessage(error, "Failed to load repository access"));
    } finally {
      setLoadingAccesses(false);
    }
  }, [repositoryId, get]);

  const loadTeamCandidates = useCallback(async () => {
    setLoadingTeams(true);
    try {
      const res = await get<RepositoryTeamCandidateResponse[]>(`/repositories/${repositoryId}/access/teams`);
      setTeamCandidates(res.data);
    } catch (error) {
      toast.error(getErrorMessage(error, "Failed to load repository teams"));
    } finally {
      setLoadingTeams(false);
    }
  }, [repositoryId, get]);

  useEffect(() => {
    void loadAccesses();
    void loadTeamCandidates();
  }, [loadAccesses, loadTeamCandidates]);

  useEffect(() => {
    const query = userQuery.trim();
    if (query.length < 2) {
      setUserResults([]);
      setSearchingUsers(false);
      return;
    }

    let cancelled = false;
    setSearchingUsers(true);

    const timeoutId = window.setTimeout(async () => {
      try {
        const res = await get<UserSearchResponse>(`/users?q=${encodeURIComponent(query)}`);
        if (!cancelled) {
          setUserResults(res.data.users);
        }
      } catch {
        if (!cancelled) {
          setUserResults([]);
        }
      } finally {
        if (!cancelled) {
          setSearchingUsers(false);
        }
      }
    }, 250);

    return () => {
      cancelled = true;
      window.clearTimeout(timeoutId);
    };
  }, [userQuery, get]);

  const handleRemoveAccess = async (access: RepositoryAccessResponse) => {
    const key = `${access.type}-${access.id}`;
    const endpoint = access.type === "TEAM"
      ? `/repositories/${repositoryId}/access/teams/${access.id}`
      : `/repositories/${repositoryId}/access/users/${access.id}`;

    setRemovingKey(key);
    try {
      await apiDelete(endpoint);
      await loadAccesses();
      toast.success("Access removed");
    } catch (error) {
      toast.error(getErrorMessage(error, "Failed to remove access"));
    } finally {
      setRemovingKey(null);
    }
  };

  const handleAddUserAccess = async () => {
    if (!selectedUser) return;

    const payload: GrantUserAccessRequest = {
      userId: selectedUser.id,
      accessLevel: userAccessLevel,
    };

    setAddingUser(true);
    try {
      await post<void>(`/repositories/${repositoryId}/access/users`, payload);
      toast.success(`Added ${selectedUser.username} as collaborator`);
      setSelectedUser(null);
      setUserQuery("");
      setUserResults([]);
      setUserAccessLevel("READ");
      await loadAccesses();
    } catch (error) {
      toast.error(getErrorMessage(error, "Failed to add user collaborator"));
    } finally {
      setAddingUser(false);
    }
  };

  const handleAddTeamAccess = async () => {
    if (!selectedTeam) return;

    const payload: GrantTeamAccessRequest = {
      teamId: selectedTeam.id,
      accessLevel: teamAccessLevel,
    };

    setAddingTeam(true);
    try {
      await post<void>(`/repositories/${repositoryId}/access/teams`, payload);
      toast.success(`Granted ${selectedTeam.name} team access`);
      setSelectedTeam(null);
      setTeamQuery("");
      setTeamAccessLevel("READ");
      await loadAccesses();
    } catch (error) {
      toast.error(getErrorMessage(error, "Failed to add team access"));
    } finally {
      setAddingTeam(false);
    }
  };

  const filteredTeams = useMemo(() => {
    const query = teamQuery.trim().toLowerCase();
    if (!query) return [];
    return teamCandidates
      .filter((team) => team.name.toLowerCase().includes(query))
      .slice(0, 20);
  }, [teamCandidates, teamQuery]);

  const accessVariant = (level: string) => {
    switch (level.toUpperCase()) {
      case "ADMIN": return "danger" as const;
      case "WRITE": return "warning" as const;
      case "READ": return "info" as const;
      default: return "neutral" as const;
    }
  };

  return (
    <Section title="Access Management" description="Manage who can access this repository">
      <Card>
        <div className="space-y-5">
          <div className="grid gap-5 lg:grid-cols-2">
            <div className="space-y-2">
              <h4 className="text-sm font-semibold">Add User Collaborator</h4>
              <p className="text-xs text-[var(--color-text-muted)]">
                Add any existing Gitty user directly to this repository.
              </p>

              <div className="relative">
                <Input
                  value={userQuery}
                  onChange={(e) => {
                    setSelectedUser(null);
                    setUserQuery(e.target.value);
                  }}
                  placeholder="Search users by username or email..."
                />

                {userQuery.trim().length >= 2 && !selectedUser && (
                  <div className="absolute z-10 mt-1 max-h-44 w-full overflow-y-auto rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] shadow-sm">
                    {searchingUsers ? (
                      <div className="px-3 py-2 text-xs text-[var(--color-text-muted)]">Searching...</div>
                    ) : userResults.length > 0 ? (
                      userResults.map((user) => (
                        <button
                          key={user.id}
                          type="button"
                          onClick={() => {
                            setSelectedUser(user);
                            setUserQuery(user.username);
                            setUserResults([]);
                          }}
                          className="flex w-full items-center justify-between px-3 py-2 text-left text-sm hover:bg-[var(--color-bg-subtle)]"
                        >
                          <span className="font-medium">{user.username}</span>
                          <span className="text-xs text-[var(--color-text-muted)]">{user.email}</span>
                        </button>
                      ))
                    ) : (
                      <div className="px-3 py-2 text-xs text-[var(--color-text-muted)]">No users found</div>
                    )}
                  </div>
                )}
              </div>

              {selectedUser && (
                <p className="text-xs text-[var(--color-text-muted)]">
                  Selected: <span className="font-medium text-[var(--color-text)]">{selectedUser.username}</span>
                </p>
              )}

              <div className="flex items-center gap-2">
                <Select
                  value={userAccessLevel}
                  onChange={(e) => setUserAccessLevel(e.target.value as AccessLevel)}
                  className="max-w-40"
                >
                  <option value="READ">Read</option>
                  <option value="WRITE">Write</option>
                  <option value="ADMIN">Admin</option>
                </Select>
                <Button
                  type="button"
                  size="sm"
                  variant="primary"
                  onClick={handleAddUserAccess}
                  loading={addingUser}
                  disabled={!selectedUser}
                >
                  Add User
                </Button>
              </div>
            </div>

            <div className="space-y-2">
              <h4 className="text-sm font-semibold">Add Team Access</h4>
              <p className="text-xs text-[var(--color-text-muted)]">
                Teams must belong to the organization that owns this repository.
              </p>

              <div className="relative">
                <Input
                  value={teamQuery}
                  onChange={(e) => {
                    setSelectedTeam(null);
                    setTeamQuery(e.target.value);
                  }}
                  placeholder={loadingTeams ? "Loading teams..." : "Search teams..."}
                  disabled={loadingTeams}
                />

                {teamQuery.trim().length >= 1 && !selectedTeam && !loadingTeams && (
                  <div className="absolute z-10 mt-1 max-h-44 w-full overflow-y-auto rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] shadow-sm">
                    {filteredTeams.length > 0 ? (
                      filteredTeams.map((team) => (
                        <button
                          key={team.id}
                          type="button"
                          onClick={() => {
                            setSelectedTeam(team);
                            setTeamQuery(team.name);
                          }}
                          className="flex w-full items-center px-3 py-2 text-left text-sm hover:bg-[var(--color-bg-subtle)]"
                        >
                          {team.name}
                        </button>
                      ))
                    ) : (
                      <div className="px-3 py-2 text-xs text-[var(--color-text-muted)]">No teams found</div>
                    )}
                  </div>
                )}
              </div>

              {selectedTeam && (
                <p className="text-xs text-[var(--color-text-muted)]">
                  Selected: <span className="font-medium text-[var(--color-text)]">{selectedTeam.name}</span>
                </p>
              )}

              <div className="flex items-center gap-2">
                <Select
                  value={teamAccessLevel}
                  onChange={(e) => setTeamAccessLevel(e.target.value as AccessLevel)}
                  className="max-w-40"
                >
                  <option value="READ">Read</option>
                  <option value="WRITE">Write</option>
                  <option value="ADMIN">Admin</option>
                </Select>
                <Button
                  type="button"
                  size="sm"
                  variant="primary"
                  onClick={handleAddTeamAccess}
                  loading={addingTeam}
                  disabled={!selectedTeam || loadingTeams}
                >
                  Add Team
                </Button>
              </div>
            </div>
          </div>

          <div className="border-t border-[var(--color-border)] pt-4">
            <h4 className="mb-3 text-sm font-semibold">Current Access</h4>
            {loadingAccesses ? (
              <div className="flex justify-center py-4">
                <LoadingSpinner />
              </div>
            ) : accesses.length > 0 ? (
              <div className="divide-y divide-[var(--color-border)] -mx-4 -mb-4">
                {accesses.map((access) => {
                  const key = `${access.type}-${access.id}`;
                  return (
                    <div key={key} className="flex items-center gap-3 px-4 py-3">
                      {access.type === "TEAM" ? (
                        <UserGroupIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
                      ) : (
                        <UserIcon className="h-4 w-4 text-[var(--color-text-muted)]" />
                      )}
                      <div className="flex-1">
                        <span className="text-sm font-medium">{access.name}</span>
                        <span className="ml-2 text-xs text-[var(--color-text-muted)]">{access.type.toLowerCase()}</span>
                      </div>
                      <Badge variant={accessVariant(access.accessLevel)}>
                        {access.accessLevel.toLowerCase()}
                      </Badge>
                      <button
                        onClick={() => handleRemoveAccess(access)}
                        className="rounded p-1 text-[var(--color-text-muted)] hover:text-danger-600 disabled:cursor-not-allowed disabled:opacity-40"
                        aria-label="Remove access"
                        disabled={removingKey === key}
                      >
                        <TrashIcon className="h-4 w-4" />
                      </button>
                    </div>
                  );
                })}
              </div>
            ) : (
              <p className="py-4 text-center text-sm text-[var(--color-text-muted)]">
                No explicit access grants. Access may be inherited from the organization.
              </p>
            )}
          </div>
        </div>
      </Card>
    </Section>
  );
}
