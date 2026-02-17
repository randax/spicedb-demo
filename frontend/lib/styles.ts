import clsx, { type ClassValue } from "clsx";

export function cn(...inputs: ClassValue[]) {
  return clsx(inputs);
}

export const statusColors: Record<string, string> = {
  open: "success",
  merged: "info",
  closed: "danger",
  approved: "success",
  changes_requested: "danger",
  commented: "neutral",
};

export const roleColors: Record<string, string> = {
  OWNER: "danger",
  ADMIN: "warning",
  MEMBER: "info",
  BILLING: "neutral",
};

export const accessLevelColors: Record<string, string> = {
  ADMIN: "danger",
  WRITE: "warning",
  READ: "info",
};

export const visibilityColors: Record<string, string> = {
  PUBLIC: "success",
  PRIVATE: "warning",
};
