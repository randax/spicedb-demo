# SpiceDB Playground Guide

The SpiceDB Playground is an interactive tool for exploring and modifying authorization policies in Gitty. It provides a full-featured environment for schema editing, relationship management, permission testing, and version control.

## Accessing the Playground

Navigate to **Playground** in the main navigation bar, or visit `/playground` directly.

## Layout

The playground uses a split-pane layout for efficient workflow:
- **Left pane**: Schema Editor with Monaco editor and toolbar
- **Right pane**: Relationships Explorer with filtering and search
- **Bottom panel**: Permission Tester (collapsible via header button)
- **Secondary navigation**: Assertions, Versions, and Import/Export accessible via header menu

You can resize the left/right panes by dragging the divider. Your layout preferences are saved automatically.

## Features

### Schema Editor

The Schema Editor uses Monaco (the VS Code editor) with custom SpiceDB syntax highlighting.

**Key Actions:**
- **Apply Schema**: Validates the schema first, then shows a confirmation dialog with diff preview. Apply is blocked if validation errors exist.
- **Validate**: Checks the schema for errors without applying
- **Save Version**: Saves the current schema as a named version
- **Diff**: Shows differences between the editor content and the currently applied schema

**Validation is enforced** - you cannot apply an invalid schema. The backend also performs validation before writing to SpiceDB.

### Apply Confirmation Flow

When you click "Apply Schema":
1. The schema is validated automatically
2. If validation fails, errors are displayed and apply is blocked
3. If validation passes, a confirmation dialog appears showing:
   - Line-by-line diff of changes
   - Summary of additions/removals
   - Checkbox to confirm understanding
4. Click "Confirm Apply" to write the schema to SpiceDB
5. A new version is automatically created

**Keyboard Shortcuts:**
- The editor supports standard Monaco shortcuts (Ctrl+Z for undo, Ctrl+F for find, etc.)

**Auto-Save:** The editor automatically saves drafts to localStorage every 5 seconds.

### Relationship Explorer

Browse, create, and delete SpiceDB relationships.

**Filtering:**
- Filter by resource type (organization, team, repository, pull_request, branch)
- Pagination with 50 items per page

**Search:**
- Use the search input in the toolbar to filter relationships by any field
- Search is case-insensitive and matches against resource type, resource ID, relation, subject type, subject ID, and subject relation
- Results update as you type (with 300ms debounce)
- The toolbar displays "X-Y of Z relationships" showing your position within the total result set

**Creating Relationships:**
- Click "Add Relationship" to open the creation form
- Select resource type, then search for the resource ID using the autocomplete dropdown
- Select a relation from the dropdown
- Select subject type, then search for the subject ID using the autocomplete dropdown
- Optional: specify a subject relation (e.g., `effective_member` for team subjects)
- Entity dropdowns auto-populate from the database - type to search for specific entities

**Deleting Relationships:**
- Click the trash icon on any relationship row
- Confirm the deletion in the dialog

### Permission Tester

Test permission checks interactively against the running SpiceDB instance.

**Usage:**
1. Select a subject type from the dropdown (user, team, organization, repository)
2. Search for a subject ID using the autocomplete dropdown (type to search entities from the database)
3. Optionally enter a subject relation (e.g., `effective_member`)
4. Select a resource type - permissions are automatically populated from the current schema
5. Choose a permission from the dropdown (or type manually if schema permissions aren't available)
6. Search for a resource ID using the autocomplete dropdown
7. Click "Check Permission"

**Results:**
- **ALLOWED** (green): The subject has the specified permission on the resource
- **DENIED** (red): No permission path was found

**History:**
- Recent checks are shown in the history panel
- Click any history entry to re-run the same check

### Assertions

Define expected permission outcomes and validate them in bulk.

**Creating Assertions:**
- Choose `assertTrue` (expect ALLOWED) or `assertFalse` (expect DENIED)
- Specify subject, permission, and resource
- Add an optional description

**Editing Assertions:**
- Click the pencil icon on any assertion card to open the edit modal
- Modify any field (assertion type, subject, permission, resource, description)
- Click "Save" to apply changes

**Running Validation:**
- Click "Run All" to execute all assertions
- Results show pass/fail status with expected vs actual outcomes
- Failed assertions highlight the discrepancy

**Running Individual Assertions:**
- Click the play icon on any assertion card to run it individually
- The result is displayed inline with a highlighted border (green for pass, red for fail)
- The highlight auto-clears after 5 seconds
- A toast notification shows the pass/fail result

### Version History

Track schema changes with versioning, diff comparison, and rollback.

**Saving Versions:**
- Click "Save Current Version" and provide a name and description
- Version numbers are auto-incremented (v1.0.0, v1.1.0, v1.2.0, ...)

**Comparing Versions:**
- Click "Diff" on any version to compare it with the previous version
- Diff view shows additions (green) and removals (red)

**Rolling Back:**
- Click "Rollback" on any non-current version
- A diff preview shows changes between current schema and target version
- Confirm the rollback (a new version is created, history is preserved)
- The selected schema is applied to SpiceDB

### Import/Export

Export and import the full workspace as YAML.

**Export:**
- Click "Generate Export" to create a YAML representation
- Click "Download YAML" to save as a file
- Includes: schema, relationships, and assertions

**Import:**
- Upload a YAML file or paste content directly
- Use the individual playground features to apply imported data

## Common Tasks

### Testing a New Permission

1. Edit the schema in the left pane (Schema Editor)
2. Add a new permission to a definition
3. Click "Validate" to check for errors
4. Click "Apply Schema" - validation runs automatically, then a confirmation dialog shows the diff
5. Review the diff and confirm to push to SpiceDB
6. Open the Permission Tester (bottom panel)
7. Select the resource type - permissions auto-populate from the schema
8. Select the new permission and test with a subject and resource
9. Create an assertion to codify the expected behavior

### Debugging Access Issues

1. Open the Permission Tester
2. Select the subject type and search for the subject entity
3. Select the permission and resource
4. Review the result and reason
5. Check the Relationships Explorer (right pane) to verify the relationships exist
6. Use the search bar to quickly find relevant relationships
7. Check if the schema defines the expected permission path

### Modifying the Authorization Model

1. Save the current schema as a version (for rollback safety)
2. Make changes in the Schema Editor (left pane)
3. Click "Apply Schema" - validation is enforced, and a confirmation dialog shows a diff preview
4. Run existing assertions to check for regressions
5. If something breaks, open Versions from the header menu and rollback to the saved version

## Troubleshooting

**Schema validation fails silently:** The validation tries to write the schema to SpiceDB. If SpiceDB is unreachable, the error will be displayed in the validation panel.

**Relationships not appearing:** Ensure the resource type filter is set correctly or set to "All Types". Try using the search bar to find specific relationships.

**Permission check returns unexpected results:** Check that the schema has been applied (look at the version indicator in the Schema Editor toolbar).

**Version save fails:** Ensure the schema has been applied to SpiceDB first. The save version feature captures the currently applied schema.

**Entity search returns no results:** Entity search queries the PostgreSQL database. Ensure the entities (users, organizations, teams, repositories) have been created in the system first.
