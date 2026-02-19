import type * as MonacoNamespace from "monaco-editor";
import {
  FRONTEND_RELATIONS_BY_TYPE,
  FRONTEND_RESOURCE_TYPES,
} from "@/lib/playground-schema-compat";

export type Monaco = typeof MonacoNamespace;

type CompletionDraft = Omit<MonacoNamespace.languages.CompletionItem, "range">;
type CompletionContext = MonacoNamespace.languages.CompletionContext;
type Position = MonacoNamespace.Position;
type ITextModel = MonacoNamespace.editor.ITextModel;
type FrontendResourceType = (typeof FRONTEND_RESOURCE_TYPES)[number];

const LANGUAGE_ID = "spicedb";
const TRIGGER_CHARACTERS = [" ", ":", "#", "-", ">", "|", "="];
const SPICEDB_INTELLISENSE_KEY = "__gitty_spicedb_intellisense_state__";
const CORE_SCHEMA_TYPES = ["user", ...FRONTEND_RESOURCE_TYPES];

interface DefinitionInfo {
  name: string;
  startLine: number;
  endLine: number;
  relations: Set<string>;
  permissions: Set<string>;
  relationTargets: Map<string, Set<string>>;
}

interface ParsedSchema {
  definitions: Map<string, DefinitionInfo>;
  relationSubjectRefs: Set<string>;
  allPermissions: Set<string>;
}

interface IntellisenseState {
  completionDisposable?: MonacoNamespace.IDisposable;
  providerMonaco?: Monaco;
}

const KEYWORDS = ["definition", "relation", "permission", "caveat"] as const;

function getGlobalState(): IntellisenseState {
  const g = globalThis as typeof globalThis & {
    [SPICEDB_INTELLISENSE_KEY]?: IntellisenseState;
  };

  if (!g[SPICEDB_INTELLISENSE_KEY]) {
    g[SPICEDB_INTELLISENSE_KEY] = {};
  }

  return g[SPICEDB_INTELLISENSE_KEY];
}

function stripInlineComment(line: string): string {
  const idx = line.indexOf("//");
  return idx >= 0 ? line.slice(0, idx) : line;
}

function countChar(text: string, char: string): number {
  let count = 0;
  for (const ch of text) {
    if (ch === char) {
      count += 1;
    }
  }
  return count;
}

function extractBaseType(ref: string): string {
  let value = ref.trim();
  const hashIndex = value.indexOf("#");
  if (hashIndex >= 0) {
    value = value.slice(0, hashIndex);
  }
  const colonIndex = value.indexOf(":");
  if (colonIndex >= 0) {
    value = value.slice(0, colonIndex);
  }
  return value.trim();
}

function parseRelationTargets(typeSection: string): string[] {
  return typeSection
    .split("|")
    .map((item) => extractBaseType(item))
    .filter(Boolean);
}

function parseSchema(schemaText: string): ParsedSchema {
  const lines = schemaText.split("\n");
  const definitions = new Map<string, DefinitionInfo>();
  const relationSubjectRefs = new Set<string>();
  const allPermissions = new Set<string>();

  let currentDefinition: DefinitionInfo | null = null;
  let braceDepth = 0;

  for (let i = 0; i < lines.length; i += 1) {
    const lineNumber = i + 1;
    const line = stripInlineComment(lines[i]);
    const trimmed = line.trim();

    const definitionMatch = trimmed.match(/^definition\s+([a-z_][a-z0-9_]*)\b/);
    if (definitionMatch) {
      if (currentDefinition) {
        currentDefinition.endLine = lineNumber - 1;
      }

      const definitionName = definitionMatch[1];
      const info: DefinitionInfo = {
        name: definitionName,
        startLine: lineNumber,
        endLine: lines.length,
        relations: new Set<string>(),
        permissions: new Set<string>(),
        relationTargets: new Map<string, Set<string>>(),
      };

      definitions.set(definitionName, info);
      currentDefinition = info;

      braceDepth = countChar(line, "{") - countChar(line, "}");
      if (braceDepth <= 0 && line.includes("}")) {
        currentDefinition.endLine = lineNumber;
        currentDefinition = null;
      }
      continue;
    }

    if (!currentDefinition) {
      continue;
    }

    const relationMatch = trimmed.match(/^relation\s+([a-z_][a-z0-9_]*)\s*:\s*(.+)$/);
    if (relationMatch) {
      const relationName = relationMatch[1];
      const typeSection = relationMatch[2].trim();
      currentDefinition.relations.add(relationName);

      const targets = parseRelationTargets(typeSection);
      if (targets.length > 0) {
        currentDefinition.relationTargets.set(relationName, new Set(targets));
      }

      for (const ref of typeSection.split("|")) {
        const cleaned = ref.trim();
        if (cleaned.includes("#")) {
          relationSubjectRefs.add(cleaned);
        }
      }
    }

    const permissionMatch = trimmed.match(/^permission\s+([a-z_][a-z0-9_]*)\s*=/);
    if (permissionMatch) {
      const permissionName = permissionMatch[1];
      currentDefinition.permissions.add(permissionName);
      allPermissions.add(permissionName);
    }

    braceDepth += countChar(line, "{") - countChar(line, "}");
    if (braceDepth <= 0 && line.includes("}")) {
      currentDefinition.endLine = lineNumber;
      currentDefinition = null;
    }
  }

  return {
    definitions,
    relationSubjectRefs,
    allPermissions,
  };
}

function getCurrentDefinition(parsed: ParsedSchema, lineNumber: number): DefinitionInfo | null {
  for (const info of parsed.definitions.values()) {
    if (lineNumber >= info.startLine && lineNumber <= info.endLine) {
      return info;
    }
  }
  return null;
}

function makeCompletion(
  monaco: Monaco,
  label: string,
  kind: MonacoNamespace.languages.CompletionItemKind,
  detail: string,
  insertText?: string,
  insertTextRules?: MonacoNamespace.languages.CompletionItemInsertTextRule,
  sortText?: string
): CompletionDraft {
  return {
    label,
    kind,
    insertText: insertText ?? label,
    insertTextRules,
    detail,
    sortText: sortText ?? `z_${label}`,
  };
}

function dedupeAndSort(items: CompletionDraft[]): CompletionDraft[] {
  const seen = new Set<string>();
  const unique: CompletionDraft[] = [];

  for (const item of items) {
    const key = `${String(item.label)}::${item.kind}::${item.insertText ?? ""}`;
    if (seen.has(key)) {
      continue;
    }
    seen.add(key);
    unique.push(item);
  }

  return unique.sort((a, b) => {
    const aSort = a.sortText ?? String(a.label);
    const bSort = b.sortText ?? String(b.label);
    if (aSort !== bSort) {
      return aSort.localeCompare(bSort);
    }
    return String(a.label).localeCompare(String(b.label));
  });
}

function getLinePrefix(model: ITextModel, position: Position): string {
  return model.getLineContent(position.lineNumber).slice(0, position.column - 1);
}

function getGlobalKeywordSuggestions(monaco: Monaco): CompletionDraft[] {
  const keywordItems = KEYWORDS.map((keyword) =>
    makeCompletion(
      monaco,
      keyword,
      monaco.languages.CompletionItemKind.Keyword,
      "SpiceDB keyword",
      keyword,
      undefined,
      `3_${keyword}`
    )
  );

  const snippetItems: CompletionDraft[] = [
    makeCompletion(
      monaco,
      "definition",
      monaco.languages.CompletionItemKind.Snippet,
      "Definition block snippet",
      "definition ${1:resource} {\n  ${2}\n}",
      monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
      "1_definition_snippet"
    ),
    makeCompletion(
      monaco,
      "relation",
      monaco.languages.CompletionItemKind.Snippet,
      "Relation snippet",
      "relation ${1:reader}: ${2:user}",
      monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
      "1_relation_snippet"
    ),
    makeCompletion(
      monaco,
      "permission",
      monaco.languages.CompletionItemKind.Snippet,
      "Permission snippet",
      "permission ${1:view} = ${2:reader}",
      monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
      "1_permission_snippet"
    ),
  ];

  return [...snippetItems, ...keywordItems];
}

function getDefinitionTypeSuggestions(monaco: Monaco, parsed: ParsedSchema): CompletionDraft[] {
  const knownTypes = new Set<string>(CORE_SCHEMA_TYPES);
  for (const typeName of parsed.definitions.keys()) {
    knownTypes.add(typeName);
  }

  return Array.from(knownTypes).map((typeName) =>
    makeCompletion(
      monaco,
      typeName,
      monaco.languages.CompletionItemKind.Class,
      "Schema type",
      typeName,
      undefined,
      `2_${typeName}`
    )
  );
}

function getRelationNameSuggestions(monaco: Monaco, currentDefinition: DefinitionInfo | null): CompletionDraft[] {
  if (!currentDefinition) {
    return [];
  }

  const relationNames = FRONTEND_RELATIONS_BY_TYPE[currentDefinition.name as FrontendResourceType];
  if (!relationNames) {
    return [];
  }

  return relationNames.map((relationName) =>
    makeCompletion(
      monaco,
      relationName,
      monaco.languages.CompletionItemKind.Property,
      `${currentDefinition.name} relation`,
      relationName,
      undefined,
      `1_${relationName}`
    )
  );
}

function getRelationTypeSuggestions(monaco: Monaco, parsed: ParsedSchema): CompletionDraft[] {
  const items: CompletionDraft[] = [];

  const typeRefs = new Set<string>(CORE_SCHEMA_TYPES);
  for (const typeName of parsed.definitions.keys()) {
    typeRefs.add(typeName);
  }

  for (const typeName of typeRefs) {
    items.push(
      makeCompletion(
        monaco,
        typeName,
        monaco.languages.CompletionItemKind.Class,
        "Relation target type",
        typeName,
        undefined,
        `1_${typeName}`
      )
    );
  }

  items.push(
    makeCompletion(
      monaco,
      "user:*",
      monaco.languages.CompletionItemKind.Value,
      "Wildcard subject",
      "user:*",
      undefined,
      "1_user_wildcard"
    )
  );

  for (const ref of parsed.relationSubjectRefs) {
    items.push(
      makeCompletion(
        monaco,
        ref,
        monaco.languages.CompletionItemKind.Value,
        "Relation subject reference",
        ref,
        undefined,
        `2_${ref}`
      )
    );
  }

  return items;
}

function getPermissionExpressionSuggestions(
  monaco: Monaco,
  currentDefinition: DefinitionInfo | null
): CompletionDraft[] {
  const items: CompletionDraft[] = [];

  if (currentDefinition) {
    for (const relationName of currentDefinition.relations) {
      items.push(
        makeCompletion(
          monaco,
          relationName,
          monaco.languages.CompletionItemKind.Field,
          "Relation",
          relationName,
          undefined,
          `1_${relationName}`
        )
      );
    }

    for (const permissionName of currentDefinition.permissions) {
      items.push(
        makeCompletion(
          monaco,
          permissionName,
          monaco.languages.CompletionItemKind.Method,
          "Permission",
          permissionName,
          undefined,
          `1_${permissionName}`
        )
      );
    }
  }

  items.push(
    makeCompletion(
      monaco,
      "+",
      monaco.languages.CompletionItemKind.Operator,
      "Union operator",
      "+",
      undefined,
      "2_plus"
    ),
    makeCompletion(
      monaco,
      "&",
      monaco.languages.CompletionItemKind.Operator,
      "Intersection operator",
      "&",
      undefined,
      "2_and"
    ),
    makeCompletion(
      monaco,
      "-",
      monaco.languages.CompletionItemKind.Operator,
      "Exclusion operator",
      "-",
      undefined,
      "2_minus"
    ),
    makeCompletion(
      monaco,
      "()",
      monaco.languages.CompletionItemKind.Snippet,
      "Grouping",
      "(${1:expression})",
      monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
      "2_group"
    ),
    makeCompletion(
      monaco,
      "relation->permission",
      monaco.languages.CompletionItemKind.Snippet,
      "Arrow relation permission",
      "${1:relation}->${2:permission}",
      monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet,
      "2_arrow"
    )
  );

  return items;
}

function getArrowPermissionSuggestions(
  monaco: Monaco,
  parsed: ParsedSchema,
  currentDefinition: DefinitionInfo | null,
  linePrefix: string
): CompletionDraft[] {
  const sourceMatch = linePrefix.match(/([a-z_][a-z0-9_]*)\s*->\s*[a-z_0-9]*$/);
  const sourceRelation = sourceMatch?.[1] ?? null;
  const targetPermissions = new Set<string>();

  if (sourceRelation && currentDefinition) {
    const targetTypes = currentDefinition.relationTargets.get(sourceRelation);
    if (targetTypes) {
      for (const targetType of targetTypes) {
        const targetDefinition = parsed.definitions.get(targetType);
        if (!targetDefinition) {
          continue;
        }
        for (const permissionName of targetDefinition.permissions) {
          targetPermissions.add(permissionName);
        }
      }
    }
  }

  if (targetPermissions.size === 0) {
    for (const permissionName of parsed.allPermissions) {
      targetPermissions.add(permissionName);
    }
  }

  return Array.from(targetPermissions).map((permissionName) =>
    makeCompletion(
      monaco,
      permissionName,
      monaco.languages.CompletionItemKind.Method,
      "Target permission",
      permissionName,
      undefined,
      `1_${permissionName}`
    )
  );
}

function isDefinitionTypeContext(linePrefix: string): boolean {
  return /\bdefinition\s+[a-z_0-9]*$/.test(linePrefix);
}

function isRelationNameContext(linePrefix: string): boolean {
  return /^\s*relation\s+[a-z_0-9]*$/.test(linePrefix);
}

function isRelationTypeContext(linePrefix: string): boolean {
  return /^\s*relation\s+[a-z_][a-z0-9_]*\s*:\s*[^=]*$/.test(linePrefix);
}

function isPermissionExpressionContext(linePrefix: string): boolean {
  return /^\s*permission\s+[a-z_][a-z0-9_]*\s*=/.test(linePrefix);
}

function isArrowContext(linePrefix: string): boolean {
  return /->\s*[a-z_0-9]*$/.test(linePrefix);
}

function buildSuggestions(
  monaco: Monaco,
  model: ITextModel,
  position: Position,
  _context: CompletionContext
): CompletionDraft[] {
  const schemaText = model.getValue();
  const parsed = parseSchema(schemaText);
  const currentDefinition = getCurrentDefinition(parsed, position.lineNumber);
  const linePrefix = getLinePrefix(model, position);

  let suggestions: CompletionDraft[] = [];

  if (isArrowContext(linePrefix)) {
    suggestions = getArrowPermissionSuggestions(monaco, parsed, currentDefinition, linePrefix);
  } else if (isPermissionExpressionContext(linePrefix)) {
    suggestions = getPermissionExpressionSuggestions(monaco, currentDefinition);
  } else if (isRelationTypeContext(linePrefix)) {
    suggestions = getRelationTypeSuggestions(monaco, parsed);
  } else if (isRelationNameContext(linePrefix)) {
    suggestions = getRelationNameSuggestions(monaco, currentDefinition);
  } else if (isDefinitionTypeContext(linePrefix)) {
    suggestions = getDefinitionTypeSuggestions(monaco, parsed);
  }

  if (suggestions.length === 0) {
    suggestions = getGlobalKeywordSuggestions(monaco);
  } else {
    suggestions = [...suggestions, ...getGlobalKeywordSuggestions(monaco)];
  }

  return dedupeAndSort(suggestions);
}

export function registerSpiceDbLanguage(monaco: Monaco): void {
  const languages = monaco.languages.getLanguages();
  if (!languages.some((lang) => lang.id === LANGUAGE_ID)) {
    monaco.languages.register({ id: LANGUAGE_ID });
  }

  monaco.languages.setMonarchTokensProvider(LANGUAGE_ID, {
    keywords: ["definition", "relation", "permission", "caveat"],
    operators: ["+", "-", "|", "->", "#", "&"],
    tokenizer: {
      root: [
        [/\/\/.*$/, "comment"],
        [
          /[a-zA-Z_]\w*/,
          {
            cases: {
              "@keywords": "keyword",
              "@default": "identifier",
            },
          },
        ],
        [/[{}()]/, "delimiter.bracket"],
        [/[+\-|#]/, "operator"],
        [/->/, "operator"],
        [/:/, "delimiter"],
        [/\*/, "operator"],
      ],
    },
  });

  const state = getGlobalState();
  if (state.completionDisposable && state.providerMonaco === monaco) {
    return;
  }

  if (state.completionDisposable) {
    state.completionDisposable.dispose();
  }

  state.completionDisposable = monaco.languages.registerCompletionItemProvider(LANGUAGE_ID, {
    triggerCharacters: TRIGGER_CHARACTERS,
    provideCompletionItems: (model, position, context) => {
      const suggestions = buildSuggestions(monaco, model, position, context);
      const word = model.getWordUntilPosition(position);
      const range: MonacoNamespace.IRange = {
        startLineNumber: position.lineNumber,
        endLineNumber: position.lineNumber,
        startColumn: word.startColumn,
        endColumn: word.endColumn,
      };

      return {
        suggestions: suggestions.map((item) => ({
          ...item,
          range,
        })),
      };
    },
  });
  state.providerMonaco = monaco;
}
