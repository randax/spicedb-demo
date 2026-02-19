export const PLAYGROUND_SCHEMA_ROLLBACK_EVENT = "playground:schema-rollback";

export interface PlaygroundSchemaRollbackEventDetail {
  schemaContent: string;
  versionNumber: string;
}
