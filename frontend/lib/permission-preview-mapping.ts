import type { AccessLevel, OrganizationRole } from "@/types/api";

export interface PermissionPreviewMapping {
  relation: string;
  summary: string;
}

export const TEAM_MEMBER_PREVIEW: PermissionPreviewMapping = {
  relation: "member",
  summary: "effective_member, view",
};

const repositoryAccessMap: Record<AccessLevel, PermissionPreviewMapping> = {
  READ: { relation: "read", summary: "view, pull" },
  WRITE: { relation: "write", summary: "view, pull, push" },
  ADMIN: { relation: "admin", summary: "view, pull, push, delete, manage_access" },
};

const organizationRoleMap: Record<OrganizationRole, PermissionPreviewMapping> = {
  MEMBER: { relation: "member", summary: "view" },
  ADMIN: { relation: "admin", summary: "view, create_team, create_repository, invite_member" },
  OWNER: { relation: "owner", summary: "view, create_team, create_repository, invite_member, manage_billing" },
  BILLING: { relation: "billing", summary: "manage_billing" },
};

export function mapRepositoryAccessLevel(level: AccessLevel): PermissionPreviewMapping {
  return repositoryAccessMap[level];
}

export function mapOrganizationRole(role: OrganizationRole): PermissionPreviewMapping {
  return organizationRoleMap[role];
}

export function relationToAccessLevel(relation: string): AccessLevel | null {
  switch (relation.toLowerCase()) {
    case "read":
      return "READ";
    case "write":
      return "WRITE";
    case "admin":
      return "ADMIN";
    default:
      return null;
  }
}
