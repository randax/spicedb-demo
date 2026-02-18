export interface SchemaResponse {
  schemaContent: string;
  currentVersion: string;
  lastModified: string;
}

export interface ApplySchemaRequest {
  schemaContent: string;
}

export interface SchemaValidationResponse {
  valid: boolean;
  errors: ValidationError[];
  warnings: string[];
}

export interface ValidationError {
  line: number | null;
  column: number | null;
  message: string;
}

export interface RelationshipResponse {
  id: string;
  resourceType: string;
  resourceId: string;
  resourceLabel: string;
  relation: string;
  subjectType: string;
  subjectId: string;
  subjectLabel: string;
  subjectRelation: string | null;
}

export interface CreateRelationshipRequest {
  resourceType: string;
  resourceId: string;
  relation: string;
  subjectType: string;
  subjectId: string;
  subjectRelation?: string;
}

export interface PermissionCheckRequest {
  subject: string;
  permission: string;
  resource: string;
}

export interface PermissionCheckResponse {
  allowed: boolean;
  reason: string;
  permissionPath: string[];
  durationMs: number;
}

export interface SchemaVersionResponse {
  id: string;
  versionNumber: string;
  name: string;
  description: string | null;
  createdBy: UserResponse | null;
  createdAt: string;
  isCurrent: boolean;
  schemaContent: string;
}

export interface UserResponse {
  id: string;
  username: string;
  email: string;
  displayName: string;
  avatarUrl: string | null;
  createdAt: string;
}

export interface SaveSchemaVersionRequest {
  name: string;
  description?: string;
}

export interface AssertionResponse {
  id: string;
  assertionType: string;
  subject: string;
  permission: string;
  resource: string;
  description: string | null;
  createdBy: UserResponse | null;
  createdAt: string;
}

export interface CreateAssertionRequest {
  assertionType: "assertTrue" | "assertFalse";
  subject: string;
  permission: string;
  resource: string;
  description?: string;
}

export interface ValidationResultResponse {
  totalAssertions: number;
  passed: number;
  failed: number;
  results: AssertionResult[];
}

export interface AssertionResult {
  assertion: AssertionResponse;
  passed: boolean;
  actualResult: boolean;
  expectedResult: boolean;
  reason: string;
}

export interface EntityOption {
  id: string;
  label: string;
}

export interface PaginatedRelationshipsResponse {
  items: RelationshipResponse[];
  total: number;
  page: number;
  size: number;
}

export interface UpdateAssertionRequest {
  assertionType: "assertTrue" | "assertFalse";
  subject: string;
  permission: string;
  resource: string;
  description?: string;
}
