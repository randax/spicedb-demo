export interface DiffLine {
  type: "added" | "removed" | "unchanged";
  text: string;
}

export interface DiffSummary {
  added: number;
  removed: number;
  changed: number;
}

export function calculateDiff(oldContent: string, newContent: string): DiffLine[] {
  const oldLines = oldContent.split("\n");
  const newLines = newContent.split("\n");
  const maxLen = Math.max(oldLines.length, newLines.length);
  const diffLines: DiffLine[] = [];

  for (let i = 0; i < maxLen; i++) {
    const oldLine = i < oldLines.length ? oldLines[i] : "";
    const newLine = i < newLines.length ? newLines[i] : "";

    if (oldLine !== newLine) {
      if (i < oldLines.length) diffLines.push({ type: "removed", text: oldLine });
      if (i < newLines.length) diffLines.push({ type: "added", text: newLine });
    } else {
      diffLines.push({ type: "unchanged", text: oldLine });
    }
  }

  return diffLines;
}

export function getDiffSummary(diffLines: DiffLine[]): DiffSummary {
  let added = 0;
  let removed = 0;

  for (const line of diffLines) {
    if (line.type === "added") added++;
    if (line.type === "removed") removed++;
  }

  const changed = Math.min(added, removed);
  return {
    added: added - changed,
    removed: removed - changed,
    changed,
  };
}
