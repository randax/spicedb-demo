export const FRONTEND_RESOURCE_TYPES = [
  "organization",
  "team",
  "repository",
  "pull_request",
  "branch",
] as const;

export type FrontendResourceType = (typeof FRONTEND_RESOURCE_TYPES)[number];

export const FRONTEND_SUBJECT_TYPES = [
  "user",
  ...FRONTEND_RESOURCE_TYPES,
] as const;

export type FrontendSubjectType = (typeof FRONTEND_SUBJECT_TYPES)[number];

export const FRONTEND_RELATIONS_BY_TYPE: Record<FrontendResourceType, readonly string[]> = {
  organization: ["owner", "admin", "member", "billing"],
  team: ["organization", "child", "member"],
  repository: ["organization", "admin", "write", "read", "public_reader"],
  pull_request: ["repository", "author", "reviewer"],
  branch: ["repository", "allowed_pusher", "allowed_deleter"],
};
