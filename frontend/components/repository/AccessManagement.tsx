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
import RelationshipGraphModal from "@/components/debug/RelationshipGraphModal";
import { TrashIcon, UserGroupIcon, UserIcon } from "@heroicons/react/24/outline";
import {
  mapRepositoryAccessLevel,
  relationToAccessLevel,
} from "@/lib/permission-preview-mapping";
import type {
  GraphPreviewSubject,
} from "@/lib/relationship-graph-preview";
import toast from "react-hot-toast";

interface AccessManagementProps {
  repositoryId: string;
}

interface PreviewConfig {
  subject: GraphPreviewSubject;
  summary: string;
}

function getErrorMessage(error: unknown, fallback: string) {
  if (error instanceof ApiError) {
    const message = typeof error.body?.message === "string" ? error.body.message : undefined;
    return message || error.message || fallback;
  }
  return fallback;
}

function formatUserSubject(user: UserResponse): GraphPreviewSubject {
  const label = user.displayName
    ? `${user.displayName} (@${user.username})`
    : `@${user.username}`;
  return { type: "user", id: user.id, label };
}

function formatAccessUserSubject(access: RepositoryAccessResponse): GraphPreviewSubject {
  return { type: "user", id: access.id, label: `@${access.name}` };
}

export default function AccessManagement({ repositoryId }: AccessManagementProps) {
  const { get, post, delete: apiDelete } = useApiClient();
  const [accesses, setAccesses] = useState<RepositoryAccessResponse[]>([]);
  const [loadingAccesses, setLoadingAccesses] = useState(true);
  const [currentUser, setCurrentUser] = useState<UserResponse | null>(null);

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

  const [previewUserQuery, setPreviewUserQuery] = useState("");
  const [previewUserResults, setPreviewUserResults] = useState<UserResponse[]>([]);
  const [searchingPreviewUsers, setSearchingPreviewUsers] = useState(false);
  const [previewUser, setPreviewUser] = useState<UserResponse | null>(null);

  const [previewConfig, setPreviewConfig] = useState<PreviewConfig | null>(null);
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
      const res = await get<RepositoryTeamCandidateResponse[]>(
        `/repositories/${repositoryId}/access/teams`
      );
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
    let cancelled = false;
    void get<UserResponse>("/users/me")
      .then((res) => {
        if (cancelled) return;
        setCurrentUser(res.data);
        if (!previewUser) {
          setPreviewUser(res.data);
          setPreviewUserQuery(res.data.username);
        }
      })
      .catch(() => {
        // Non-blocking: team preview will still allow manual user selection.
      });
    return () => {
      cancelled = true;
    };
  }, [get, previewUser]);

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

  useEffect(() => {
    const query = previewUserQuery.trim();
    if (query.length < 2) {
      setPreviewUserResults([]);
      setSearchingPreviewUsers(false);
      return;
    }

    let cancelled = false;
    setSearchingPreviewUsers(true);
    const timeoutId = window.setTimeout(async () => {
      try {
        const res = await get<UserSearchResponse>(`/users?q=${encodeURIComponent(query)}`);
        if (!cancelled) {
          setPreviewUserResults(res.data.users);
        }
      } catch {
        if (!cancelled) {
          setPreviewUserResults([]);
        }
      } finally {
        if (!cancelled) {
          setSearchingPreviewUsers(false);
        }
      }
    }, 250);

    return () => {
      cancelled = true;
      window.clearTimeout(timeoutId);
    };
  }, [previewUserQuery, get]);

  const openPreview = useCallback(
    (subject: GraphPreviewSubject, summary: string) => {
      setPreviewConfig({ subject, summary });
    },
    []
  );

  const previewAddUserAccess = () => {
    if (!selectedUser) return;
    const mapping = mapRepositoryAccessLevel(userAccessLevel);
    openPreview(formatUserSubject(selectedUser), mapping.summary);
  };

  const previewAddTeamAccess = () => {
    const subjectUser = previewUser || currentUser;
    if (!selectedTeam || !subjectUser) {
      toast.error("Select a preview user first.");
      return;
    }
    const mapping = mapRepositoryAccessLevel(teamAccessLevel);
    openPreview(formatUserSubject(subjectUser), mapping.summary);
  };

  const previewRevokeAccess = (access: RepositoryAccessResponse) => {
    const accessLevel = relationToAccessLevel(access.accessLevel);
    const summary = accessLevel
      ? mapRepositoryAccessLevel(accessLevel).summary
      : access.accessLevel.toLowerCase();

    if (access.type === "TEAM") {
      const subjectUser = previewUser || currentUser;
      if (!subjectUser) {
        toast.error("Select a preview user first.");
        return;
      }
      openPreview(formatUserSubject(subjectUser), summary);
      return;
    }

    openPreview(formatAccessUserSubject(access), summary);
  };

  const handleRemoveAccess = async (access: RepositoryAccessResponse) => {
    const key = `${access.type}-${access.id}`;
    const endpoint = access.type === "TEAM"
      ? `/repositories/${repositoryId}/access/teams/${access.id}`
      : `/repositories/${repositoryId}/access/users/${access.id}`;

    const accessLevel = relationToAccessLevel(access.accessLevel);
    const summary = accessLevel
      ? mapRepositoryAccessLevel(accessLevel).summary
      : access.accessLevel.toLowerCase();
    const resolvedPreviewUser = previewUser || currentUser;
    const postSubject = access.type === "TEAM"
      ? (resolvedPreviewUser ? formatUserSubject(resolvedPreviewUser) : null)
      : formatAccessUserSubject(access);

    setRemovingKey(key);
    try {
      await apiDelete(endpoint);
      await loadAccesses();
      toast.success("Access removed");
      if (postSubject) {
        openPreview(postSubject, summary);
      }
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
    const targetUser = selectedUser;
    const mapping = mapRepositoryAccessLevel(userAccessLevel);

    setAddingUser(true);
    try {
      await post<void>(`/repositories/${repositoryId}/access/users`, payload);
      toast.success(`Added ${targetUser.username} as collaborator`);
      setSelectedUser(null);
      setUserQuery("");
      setUserResults([]);
      setUserAccessLevel("READ");
      await loadAccesses();
      openPreview(formatUserSubject(targetUser), mapping.summary);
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
    const chosenPreviewUser = previewUser || currentUser;
    const mapping = mapRepositoryAccessLevel(teamAccessLevel);

    setAddingTeam(true);
    try {
      await post<void>(`/repositories/${repositoryId}/access/teams`, payload);
      toast.success(`Granted ${selectedTeam.name} team access`);
      setSelectedTeam(null);
      setTeamQuery("");
      setTeamAccessLevel("READ");
      await loadAccesses();
      if (chosenPreviewUser) {
        openPreview(formatUserSubject(chosenPreviewUser), mapping.summary);
      }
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
      case "ADMIN":
        return "danger" as const;
      case "WRITE":
        return "warning" as const;
      case "READ":
        return "info" as const;
      default:
        return "neutral" as const;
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
                  Selected:{" "}
                  <span className="font-medium text-[var(--color-text)]">{selectedUser.username}</span>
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
                  variant="secondary"
                  onClick={previewAddUserAccess}
                  disabled={!selectedUser}
                >
                  Preview
                </Button>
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
                  Selected:{" "}
                  <span className="font-medium text-[var(--color-text)]">{selectedTeam.name}</span>
                </p>
              )}

              <div className="relative">
                <Input
                  value={previewUserQuery}
                  onChange={(e) => {
                    setPreviewUser(null);
                    setPreviewUserQuery(e.target.value);
                  }}
                  placeholder="Preview as user (required for team previews)..."
                />

                {previewUserQuery.trim().length >= 2 && !previewUser && (
                  <div className="absolute z-10 mt-1 max-h-44 w-full overflow-y-auto rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] shadow-sm">
                    {searchingPreviewUsers ? (
                      <div className="px-3 py-2 text-xs text-[var(--color-text-muted)]">Searching...</div>
                    ) : previewUserResults.length > 0 ? (
                      previewUserResults.map((user) => (
                        <button
                          key={user.id}
                          type="button"
                          onClick={() => {
                            setPreviewUser(user);
                            setPreviewUserQuery(user.username);
                            setPreviewUserResults([]);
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

              {previewUser && (
                <p className="text-xs text-[var(--color-text-muted)]">
                  Previewing as:{" "}
                  <span className="font-medium text-[var(--color-text)]">{previewUser.username}</span>
                </p>
              )}
              {!previewUser && currentUser && (
                <p className="text-xs text-[var(--color-text-muted)]">
                  Previewing as current user:{" "}
                  <span className="font-medium text-[var(--color-text)]">{currentUser.username}</span>
                </p>
              )}
              {!previewUser && !currentUser && (
                <p className="text-xs text-[var(--color-text-muted)]">
                  Select a preview user to preview team-based permissions.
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
                  variant="secondary"
                  onClick={previewAddTeamAccess}
                  disabled={!selectedTeam || loadingTeams}
                >
                  Preview
                </Button>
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
                        <span className="ml-2 text-xs text-[var(--color-text-muted)]">
                          {access.type.toLowerCase()}
                        </span>
                      </div>
                      <Badge variant={accessVariant(access.accessLevel)}>
                        {access.accessLevel.toLowerCase()}
                      </Badge>
                      <Button
                        type="button"
                        size="sm"
                        variant="secondary"
                        onClick={() => previewRevokeAccess(access)}
                      >
                        Preview
                      </Button>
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

      {previewConfig && (
        <RelationshipGraphModal
          open={!!previewConfig}
          onClose={() => setPreviewConfig(null)}
          resourceType="repository"
          resourceId={repositoryId}
          resourceName={`repository/${repositoryId}`}
          subject={previewConfig.subject}
          summary={previewConfig.summary}
        />
      )}
    </Section>
  );
}
