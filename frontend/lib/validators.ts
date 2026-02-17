import { z } from "zod";

export const createOrganizationSchema = z.object({
  name: z
    .string()
    .min(1, "Name is required")
    .max(100, "Name must be 100 characters or less")
    .regex(/^[a-z0-9][a-z0-9-]*[a-z0-9]$/, "Name must be lowercase alphanumeric with hyphens, cannot start or end with a hyphen"),
  displayName: z.string().max(255, "Display name must be 255 characters or less").optional(),
  description: z.string().optional(),
});

export const updateOrganizationSchema = z.object({
  displayName: z.string().max(255, "Display name must be 255 characters or less").optional(),
  description: z.string().optional(),
});

export const createTeamSchema = z.object({
  name: z
    .string()
    .min(1, "Name is required")
    .max(100, "Name must be 100 characters or less"),
  description: z.string().optional(),
  parentTeamId: z.string().uuid().optional().nullable(),
  privacy: z.enum(["visible", "secret"]).optional(),
});

export const updateTeamSchema = z.object({
  name: z.string().max(100, "Name must be 100 characters or less").optional(),
  description: z.string().optional(),
  parentTeamId: z.string().uuid().optional().nullable(),
  privacy: z.enum(["visible", "secret"]).optional(),
});

export const createRepositorySchema = z.object({
  name: z
    .string()
    .min(1, "Name is required")
    .max(100, "Name must be 100 characters or less")
    .regex(/^[a-z0-9][a-z0-9._-]*[a-z0-9]$/, "Name must be lowercase alphanumeric with hyphens, dots, or underscores"),
  description: z.string().optional(),
  visibility: z.enum(["PUBLIC", "PRIVATE"]),
  initializeWithReadme: z.boolean().optional(),
});

export const updateRepositorySchema = z.object({
  description: z.string().optional(),
  visibility: z.enum(["PUBLIC", "PRIVATE"]).optional(),
  defaultBranch: z.string().optional(),
});

export const createPullRequestSchema = z.object({
  title: z
    .string()
    .min(1, "Title is required")
    .max(500, "Title must be 500 characters or less"),
  description: z.string().optional(),
  baseBranch: z.string().min(1, "Base branch is required"),
  headBranch: z.string().min(1, "Head branch is required"),
  reviewerIds: z.array(z.string().uuid()).optional(),
}).refine((data) => data.baseBranch !== data.headBranch, {
  message: "Base branch and head branch must be different",
  path: ["headBranch"],
});

export const updatePullRequestSchema = z.object({
  title: z.string().max(500, "Title must be 500 characters or less").optional(),
  description: z.string().optional(),
});

export const createReviewSchema = z.object({
  status: z.enum(["approved", "changes_requested", "commented"]),
  comment: z.string().optional(),
});

export const createBranchProtectionSchema = z.object({
  branchPattern: z.string().min(1, "Branch pattern is required"),
  requirePullRequest: z.boolean().optional(),
  requiredApprovals: z.number().min(0, "Required approvals must be 0 or more").optional(),
  requireCodeOwnerApproval: z.boolean().optional(),
  requireStatusChecks: z.boolean().optional(),
});

export const updateBranchProtectionSchema = z.object({
  branchPattern: z.string().optional(),
  requirePullRequest: z.boolean().optional(),
  requiredApprovals: z.number().min(0, "Required approvals must be 0 or more").optional(),
  requireCodeOwnerApproval: z.boolean().optional(),
  requireStatusChecks: z.boolean().optional(),
});

export const inviteMemberSchema = z.object({
  userIds: z.array(z.string().uuid()).min(1, "Select at least one user"),
  role: z.enum(["OWNER", "ADMIN", "MEMBER", "BILLING"]),
});

export const addTeamMembersSchema = z.object({
  userIds: z.array(z.string().uuid()).min(1, "Select at least one user"),
});

export const addRequiredTeamSchema = z.object({
  teamId: z.string().uuid("Select a team"),
  requiredApprovals: z.number().min(1, "At least 1 approval required"),
});

export type CreateOrganizationFormData = z.infer<typeof createOrganizationSchema>;
export type UpdateOrganizationFormData = z.infer<typeof updateOrganizationSchema>;
export type CreateTeamFormData = z.infer<typeof createTeamSchema>;
export type UpdateTeamFormData = z.infer<typeof updateTeamSchema>;
export type CreateRepositoryFormData = z.infer<typeof createRepositorySchema>;
export type UpdateRepositoryFormData = z.infer<typeof updateRepositorySchema>;
export type CreatePullRequestFormData = z.infer<typeof createPullRequestSchema>;
export type UpdatePullRequestFormData = z.infer<typeof updatePullRequestSchema>;
export type CreateReviewFormData = z.infer<typeof createReviewSchema>;
export type CreateBranchProtectionFormData = z.infer<typeof createBranchProtectionSchema>;
export type UpdateBranchProtectionFormData = z.infer<typeof updateBranchProtectionSchema>;
