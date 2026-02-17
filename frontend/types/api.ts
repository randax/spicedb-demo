// User types
export interface UserResponse {
  id: string;
  username: string;
  email: string;
  displayName: string;
  avatarUrl: string;
  createdAt: string;
}

export interface UserInfoResponse {
  id: string;
  username: string;
  email: string;
  displayName: string;
  avatarUrl: string;
}

export interface UpdateUserRequest {
  displayName?: string;
  avatarUrl?: string;
}

export interface UserSearchResponse {
  users: UserResponse[];
  total: number;
}

// PAT types
export interface CreatePatRequest {
  name: string;
}

export interface PatResponse {
  id: string;
  name: string;
  createdAt: string;
  lastUsedAt: string | null;
  revokedAt: string | null;
}

export interface CreatePatResponse {
  id: string;
  name: string;
  token: string;
}

// Organization types
export type OrganizationRole = "OWNER" | "ADMIN" | "MEMBER" | "BILLING";

export interface CreateOrganizationRequest {
  name: string;
  displayName?: string;
  description?: string;
}

export interface UpdateOrganizationRequest {
  displayName?: string;
  description?: string;
}

export interface OrganizationResponse {
  id: string;
  name: string;
  displayName: string;
  description: string;
  createdAt: string;
  updatedAt: string;
}

export interface OrganizationMemberResponse {
  userId: string;
  username: string;
  email: string;
  displayName: string;
  role: OrganizationRole;
  addedAt: string;
}

export interface InviteMemberRequest {
  userIds: string[];
  role: OrganizationRole;
}

export interface UpdateMemberRoleRequest {
  role: OrganizationRole;
}

// Team types
export type TeamPrivacy = "visible" | "secret";

export interface CreateTeamRequest {
  name: string;
  description?: string;
  parentTeamId?: string;
  privacy?: TeamPrivacy;
}

export interface UpdateTeamRequest {
  name?: string;
  description?: string;
  parentTeamId?: string;
  privacy?: TeamPrivacy;
}

export interface TeamResponse {
  id: string;
  organizationId: string;
  name: string;
  description: string;
  privacy: TeamPrivacy;
  parentTeamId: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface TeamMemberResponse {
  userId: string;
  username: string;
  email: string;
  displayName: string;
  addedAt: string;
}

export interface AddTeamMembersRequest {
  userIds: string[];
}

// Repository types
export type RepositoryVisibility = "PUBLIC" | "PRIVATE";
export type AccessLevel = "ADMIN" | "WRITE" | "READ";
export type AccessType = "TEAM" | "USER";

export interface CreateRepositoryRequest {
  name: string;
  description?: string;
  visibility: RepositoryVisibility;
  initializeWithReadme?: boolean;
}

export interface UpdateRepositoryRequest {
  description?: string;
  visibility?: RepositoryVisibility;
  defaultBranch?: string;
}

export interface RepositoryResponse {
  id: string;
  organizationId: string;
  organizationName: string;
  name: string;
  description: string;
  visibility: RepositoryVisibility;
  defaultBranch: string;
  createdAt: string;
  updatedAt: string;
}

export interface GrantUserAccessRequest {
  userId: string;
  accessLevel: AccessLevel;
}

export interface GrantTeamAccessRequest {
  teamId: string;
  accessLevel: AccessLevel;
}

export interface RepositoryAccessResponse {
  type: AccessType;
  id: string;
  name: string;
  accessLevel: string;
}

export interface RepositoryTeamCandidateResponse {
  id: string;
  name: string;
}

export type FileType = "FILE" | "DIRECTORY";

export interface FileTreeNode {
  name: string;
  path: string;
  type: FileType;
  size: number;
  lastCommitMessage: string;
  lastCommitDate: string;
}

export interface FileContentResponse {
  path: string;
  content: string;
  size: number;
  encoding: string;
  binary: boolean;
}

export interface CommitResponse {
  sha: string;
  message: string;
  author: string;
  authorEmail: string;
  date: string;
  parentShas: string[];
}

export interface BranchResponse {
  name: string;
  commitSha: string;
  isDefault: boolean;
}

export interface TagResponse {
  name: string;
  commitSha: string;
  message: string;
}

// Pull Request types
export type PullRequestStatus = "open" | "merged" | "closed";
export type PRReviewStatus = "approved" | "changes_requested" | "commented";
export type MergeStrategy = "merge" | "squash" | "rebase";

export interface CreatePullRequestRequest {
  title: string;
  description?: string;
  baseBranch: string;
  headBranch: string;
  reviewerIds?: string[];
}

export interface UpdatePullRequestRequest {
  title?: string;
  description?: string;
}

export interface PullRequestResponse {
  id: string;
  repositoryId: string;
  prNumber: number;
  title: string;
  description: string;
  authorId: string;
  authorUsername: string;
  baseBranch: string;
  headBranch: string;
  status: PullRequestStatus;
  mergedAt: string | null;
  mergedById: string | null;
  mergedByUsername: string | null;
  createdAt: string;
  updatedAt: string;
  reviewCount: number;
  approvalCount: number;
}

export interface CreateReviewRequest {
  status: PRReviewStatus;
  comment?: string;
}

export interface ReviewResponse {
  id: string;
  pullRequestId: string;
  reviewerId: string;
  reviewerUsername: string;
  status: PRReviewStatus;
  comment: string;
  createdAt: string;
}

export interface MergePullRequestRequest {
  mergeStrategy: MergeStrategy;
}

// Branch Protection types
export interface CreateBranchProtectionRequest {
  branchPattern: string;
  requirePullRequest?: boolean;
  requiredApprovals?: number;
  requireCodeOwnerApproval?: boolean;
  requireStatusChecks?: boolean;
}

export interface UpdateBranchProtectionRequest {
  branchPattern?: string;
  requirePullRequest?: boolean;
  requiredApprovals?: number;
  requireCodeOwnerApproval?: boolean;
  requireStatusChecks?: boolean;
}

export interface BranchProtectionResponse {
  id: string;
  repositoryId: string;
  branchPattern: string;
  requirePullRequest: boolean;
  requiredApprovals: number;
  requireCodeOwnerApproval: boolean;
  requireStatusChecks: boolean;
  requiredReviewerTeams: RequiredReviewerTeamResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface AddRequiredTeamRequest {
  teamId: string;
  requiredApprovals: number;
}

export interface RequiredReviewerTeamResponse {
  id: string;
  teamId: string;
  teamName: string;
  requiredApprovals: number;
}

// Debug types
export interface DebugInfo {
  check: string;
  result: string;
  reason: string;
  durationMs: string;
  timestamp: number;
}

// Error types
export interface ErrorResponse {
  error: string;
  message: string;
  hint?: string;
  timestamp?: string;
}

// Relationship Graph types
export interface GraphNode {
  id: string;
  type: string;
  label: string;
  highlighted: boolean;
}

export interface GraphEdge {
  source: string;
  target: string;
  relation: string;
  highlighted: boolean;
}

export interface RelationshipGraphResponse {
  nodes: GraphNode[];
  edges: GraphEdge[];
}

// Pagination
export interface PaginatedResponse<T> {
  items: T[];
  total: number;
  page: number;
  pageSize: number;
}
