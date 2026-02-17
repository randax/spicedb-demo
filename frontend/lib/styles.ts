import clsx, { type ClassValue } from "clsx";

export function cn(...inputs: ClassValue[]) {
  return clsx(inputs);
}

export const statusColors: Record<string, string> = {
  open: "badge-success",
  merged: "badge-info",
  closed: "badge-danger",
  approved: "badge-success",
  changes_requested: "badge-danger",
  commented: "badge-neutral",
};

export const roleColors: Record<string, string> = {
  OWNER: "badge-danger",
  ADMIN: "badge-warning",
  MEMBER: "badge-info",
  BILLING: "badge-neutral",
};

export const accessLevelColors: Record<string, string> = {
  ADMIN: "badge-danger",
  WRITE: "badge-warning",
  READ: "badge-info",
};

export const visibilityColors: Record<string, string> = {
  PUBLIC: "badge-success",
  PRIVATE: "badge-warning",
};
