"use client";

import Card from "@/components/ui/Card";

interface FileDiffPreviewProps {
  baseBranch: string;
  headBranch: string;
}

export default function FileDiffPreview({ baseBranch, headBranch }: FileDiffPreviewProps) {
  return (
    <Card>
      <div className="text-center py-8 text-sm text-[var(--color-text-muted)]">
        <p>
          Comparing <code className="text-xs">{headBranch}</code> with{" "}
          <code className="text-xs">{baseBranch}</code>
        </p>
        <p className="text-xs mt-1">File diff preview will load after branches are selected</p>
      </div>
    </Card>
  );
}
