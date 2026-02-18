"use client";

import { TrashIcon } from "@heroicons/react/24/outline";
import type { RelationshipResponse } from "@/types/playground";

const TYPE_COLORS: Record<string, string> = {
  user: "text-blue-600 bg-blue-50",
  organization: "text-purple-600 bg-purple-50",
  team: "text-green-600 bg-green-50",
  repository: "text-orange-600 bg-orange-50",
  pull_request: "text-pink-600 bg-pink-50",
  branch: "text-cyan-600 bg-cyan-50",
};

interface RelationshipTableProps {
  relationships: RelationshipResponse[];
  onDelete: (id: string) => void;
}

export default function RelationshipTable({ relationships, onDelete }: RelationshipTableProps) {
  return (
    <table className="w-full text-sm">
      <thead className="bg-[var(--color-surface)] sticky top-0">
        <tr>
          <th className="text-left px-4 py-2 font-medium text-[var(--color-text-muted)]">
            Subject
          </th>
          <th className="text-left px-4 py-2 font-medium text-[var(--color-text-muted)]">
            Relation
          </th>
          <th className="text-left px-4 py-2 font-medium text-[var(--color-text-muted)]">
            Resource
          </th>
          <th className="text-right px-4 py-2 font-medium text-[var(--color-text-muted)]">
            Actions
          </th>
        </tr>
      </thead>
      <tbody className="divide-y divide-[var(--color-border)]">
        {relationships.map((rel) => (
          <tr key={rel.id} className="hover:bg-[var(--color-surface)] transition-colors">
            <td className="px-4 py-2">
              <TypeBadge type={rel.subjectType} id={rel.subjectId} label={rel.subjectLabel} />
              {rel.subjectRelation && (
                <span className="ml-1 text-xs text-[var(--color-text-muted)]">
                  #{rel.subjectRelation}
                </span>
              )}
            </td>
            <td className="px-4 py-2">
              <span className="font-mono text-xs bg-[var(--color-surface)] px-2 py-0.5 rounded">
                {rel.relation}
              </span>
            </td>
            <td className="px-4 py-2">
              <TypeBadge type={rel.resourceType} id={rel.resourceId} label={rel.resourceLabel} />
            </td>
            <td className="px-4 py-2 text-right">
              <button
                onClick={() => onDelete(rel.id)}
                className="p-1 rounded text-[var(--color-text-muted)] hover:text-danger-600 hover:bg-danger-50 transition-colors"
                title="Delete relationship"
              >
                <TrashIcon className="h-4 w-4" />
              </button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function TypeBadge({ type, id, label }: { type: string; id: string; label?: string }) {
  const colorClass = TYPE_COLORS[type] || "text-neutral-600 bg-neutral-50";
  const display = label || id;
  return (
    <span
      className={`inline-flex items-center gap-1 font-mono text-xs px-1.5 py-0.5 rounded ${colorClass}`}
      title={`${type}:${id}`}
    >
      <span className="font-semibold">{type}</span>
      <span className="opacity-60">:</span>
      <span>{display}</span>
    </span>
  );
}
