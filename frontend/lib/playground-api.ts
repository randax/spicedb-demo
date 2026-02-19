import { clientApi } from "@/lib/api-client";
import type {
  SchemaResponse,
  SchemaValidationResponse,
  RelationshipResponse,
  CreateRelationshipRequest,
  PermissionCheckRequest,
  PermissionCheckResponse,
  AssertionResponse,
  CreateAssertionRequest,
  ValidationResultResponse,
  SchemaVersionResponse,
  SaveSchemaVersionRequest,
  EntityOption,
  PaginatedRelationshipsResponse,
  UpdateAssertionRequest,
  AssertionResult,
} from "@/types/playground";

export async function getSchema(): Promise<SchemaResponse> {
  const res = await clientApi.get<SchemaResponse>("/playground/schema");
  return res.data;
}

interface ApplySchemaOptions {
  name?: string;
  description?: string;
}

export async function applySchema(
  schemaContent: string,
  options?: ApplySchemaOptions
): Promise<SchemaResponse> {
  const res = await clientApi.post<SchemaResponse>("/playground/schema", {
    schemaContent,
    name: options?.name,
    description: options?.description,
  });
  return res.data;
}

export async function validateSchema(schemaContent: string): Promise<SchemaValidationResponse> {
  const res = await clientApi.post<SchemaValidationResponse>("/playground/schema/validate", {
    schemaContent,
  });
  return res.data;
}

export async function listRelationships(
  resourceType?: string,
  page: number = 0,
  size: number = 50,
  search?: string
): Promise<PaginatedRelationshipsResponse> {
  const params = new URLSearchParams();
  if (resourceType) params.set("resourceType", resourceType);
  if (search) params.set("search", search);
  params.set("page", String(page));
  params.set("size", String(size));
  const res = await clientApi.get<PaginatedRelationshipsResponse>(
    `/playground/relationships?${params.toString()}`
  );
  return res.data;
}

export async function createRelationship(
  request: CreateRelationshipRequest
): Promise<RelationshipResponse> {
  const res = await clientApi.post<RelationshipResponse>("/playground/relationships", request);
  return res.data;
}

export async function deleteRelationship(id: string): Promise<void> {
  await clientApi.delete(`/playground/relationships/${encodeURIComponent(id)}`);
}

export async function checkPermission(
  request: PermissionCheckRequest
): Promise<PermissionCheckResponse> {
  const res = await clientApi.post<PermissionCheckResponse>("/playground/check", request);
  return res.data;
}

export async function listAssertions(): Promise<AssertionResponse[]> {
  const res = await clientApi.get<AssertionResponse[]>("/playground/assertions");
  return res.data;
}

export async function createAssertion(
  request: CreateAssertionRequest
): Promise<AssertionResponse> {
  const res = await clientApi.post<AssertionResponse>("/playground/assertions", request);
  return res.data;
}

export async function deleteAssertion(id: string): Promise<void> {
  await clientApi.delete(`/playground/assertions/${id}`);
}

export async function runValidation(): Promise<ValidationResultResponse> {
  const res = await clientApi.post<ValidationResultResponse>(
    "/playground/assertions/validate",
    {}
  );
  return res.data;
}

export async function listVersions(): Promise<SchemaVersionResponse[]> {
  const res = await clientApi.get<SchemaVersionResponse[]>("/playground/schema/versions");
  return res.data;
}

export async function saveVersion(
  request: SaveSchemaVersionRequest
): Promise<SchemaVersionResponse> {
  const res = await clientApi.post<SchemaVersionResponse>(
    "/playground/schema/versions",
    request
  );
  return res.data;
}

export async function getVersion(versionId: string): Promise<SchemaVersionResponse> {
  const res = await clientApi.get<SchemaVersionResponse>(
    `/playground/schema/versions/${versionId}`
  );
  return res.data;
}

export async function getSchemaDiff(versionId: string): Promise<{ diff: string[] }> {
  const res = await clientApi.get<{ diff: string[] }>(
    `/playground/schema/diff?versionId=${versionId}`
  );
  return res.data;
}

export async function rollbackVersion(versionId: string): Promise<SchemaVersionResponse> {
  const res = await clientApi.post<SchemaVersionResponse>(
    `/playground/schema/rollback/${versionId}`,
    {}
  );
  return res.data;
}

export async function compareVersions(
  version1: string,
  version2: string
): Promise<{ diff: string[] }> {
  const res = await clientApi.get<{ diff: string[] }>(
    `/playground/schema/versions/compare?version1=${version1}&version2=${version2}`
  );
  return res.data;
}

// --- Entity Search ---

export async function searchUsers(query?: string): Promise<EntityOption[]> {
  const params = query ? `?q=${encodeURIComponent(query)}` : "";
  const res = await clientApi.get<EntityOption[]>(`/playground/entities/users${params}`);
  return res.data;
}

export async function searchOrganizations(query?: string): Promise<EntityOption[]> {
  const params = query ? `?q=${encodeURIComponent(query)}` : "";
  const res = await clientApi.get<EntityOption[]>(`/playground/entities/organizations${params}`);
  return res.data;
}

export async function searchTeams(query?: string): Promise<EntityOption[]> {
  const params = query ? `?q=${encodeURIComponent(query)}` : "";
  const res = await clientApi.get<EntityOption[]>(`/playground/entities/teams${params}`);
  return res.data;
}

export async function searchRepositories(query?: string): Promise<EntityOption[]> {
  const params = query ? `?q=${encodeURIComponent(query)}` : "";
  const res = await clientApi.get<EntityOption[]>(`/playground/entities/repositories${params}`);
  return res.data;
}

export async function searchPullRequests(query?: string): Promise<EntityOption[]> {
  const params = query ? `?q=${encodeURIComponent(query)}` : "";
  const res = await clientApi.get<EntityOption[]>(`/playground/entities/pull_requests${params}`);
  return res.data;
}

export async function searchBranches(query?: string): Promise<EntityOption[]> {
  const params = query ? `?q=${encodeURIComponent(query)}` : "";
  const res = await clientApi.get<EntityOption[]>(`/playground/entities/branches${params}`);
  return res.data;
}

// --- Schema Permissions ---

export async function getSchemaPermissions(resourceType: string): Promise<string[]> {
  const res = await clientApi.get<string[]>(
    `/playground/schema/permissions?resourceType=${encodeURIComponent(resourceType)}`
  );
  return res.data;
}

// --- Assertion Update & Run-Single ---

export async function updateAssertion(
  id: string,
  request: UpdateAssertionRequest
): Promise<AssertionResponse> {
  const res = await clientApi.put<AssertionResponse>(`/playground/assertions/${id}`, request);
  return res.data;
}

export async function runSingleAssertion(id: string): Promise<AssertionResult> {
  const res = await clientApi.post<AssertionResult>(
    `/playground/assertions/${id}/run`,
    {}
  );
  return res.data;
}

export async function exportWorkspace(): Promise<string> {
  const res = await clientApi.post<string>("/playground/export", {});
  return res.data;
}

export interface ImportResult {
  schemaApplied: boolean;
  relationshipsCreated: number;
  assertionsCreated: number;
  errors?: string[];
}

export async function importWorkspace(yamlContent: string): Promise<ImportResult> {
  const res = await clientApi.post<ImportResult>("/playground/import", yamlContent);
  return res.data;
}
