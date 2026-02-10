"use client";

import Modal from "@/components/ui/Modal";
import RelationshipGraph from "./RelationshipGraph";

interface RelationshipGraphModalProps {
  open: boolean;
  onClose: () => void;
  resourceType: string;
  resourceId: string;
  resourceName: string;
}

// Sample data generator for demo purposes
function generateSampleData(resourceType: string, resourceName: string) {
  const nodes = [
    { id: "user-1", type: "user", label: "Current User" },
    { id: "org-1", type: "organization", label: "My Org" },
    { id: "team-1", type: "team", label: "Engineering" },
    { id: `${resourceType}-1`, type: resourceType, label: resourceName },
  ];

  const edges = [
    { source: "user-1", target: "org-1", relation: "member" },
    { source: "user-1", target: "team-1", relation: "member" },
    { source: "team-1", target: "org-1", relation: "child" },
    { source: "team-1", target: `${resourceType}-1`, relation: "write" },
  ];

  return { nodes, edges };
}

export default function RelationshipGraphModal({
  open,
  onClose,
  resourceType,
  resourceId,
  resourceName,
}: RelationshipGraphModalProps) {
  const { nodes, edges } = generateSampleData(resourceType, resourceName);

  return (
    <Modal open={open} onClose={onClose} title={`Relationships: ${resourceName}`} size="xl">
      <p className="text-sm text-[var(--color-text-muted)] mb-4">
        This graph shows how permissions flow from users through teams and organizations
        to the target resource. Your access path is highlighted.
      </p>
      <RelationshipGraph nodes={nodes} edges={edges} highlightUserId="user-1" />
    </Modal>
  );
}
