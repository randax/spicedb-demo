import { ApiError } from "./api-client";

export interface ParsedError {
  title: string;
  message: string;
  hint: string;
  status: number;
  type: "permission" | "not_found" | "validation" | "server" | "unknown";
}

export function parseError(error: unknown): ParsedError {
  if (error instanceof ApiError) {
    switch (error.status) {
      case 401:
        return {
          title: "Authentication Required",
          message: "You need to sign in to access this resource.",
          hint: "Please sign in with your Zitadel account to continue.",
          status: 401,
          type: "permission",
        };
      case 403:
        return {
          title: "Permission Denied",
          message: error.body?.message as string || "You don't have permission to perform this action.",
          hint: getPermissionHint(error.body),
          status: 403,
          type: "permission",
        };
      case 404:
        return {
          title: "Not Found",
          message: error.body?.message as string || "The resource you're looking for doesn't exist.",
          hint: "Check that the URL is correct and that you have access to this resource.",
          status: 404,
          type: "not_found",
        };
      case 400:
      case 422:
        return {
          title: "Validation Error",
          message: error.body?.message as string || "The request contains invalid data.",
          hint: error.body?.hint as string || "Please check your input and try again.",
          status: error.status,
          type: "validation",
        };
      default:
        if (error.status >= 500) {
          return {
            title: "Server Error",
            message: "Something went wrong on our end.",
            hint: "Please try again later. If the problem persists, contact support.",
            status: error.status,
            type: "server",
          };
        }
        return {
          title: "Error",
          message: error.message,
          hint: "",
          status: error.status,
          type: "unknown",
        };
    }
  }

  return {
    title: "Unexpected Error",
    message: error instanceof Error ? error.message : "An unexpected error occurred.",
    hint: "Please try again. If the problem persists, contact support.",
    status: 0,
    type: "unknown",
  };
}

function getPermissionHint(body: Record<string, unknown>): string {
  const hint = body?.hint as string;
  if (hint) return hint;

  const message = (body?.message as string || "").toLowerCase();

  if (message.includes("push") || message.includes("write")) {
    return "You need write access to this repository. Ask a repository admin to grant you write access, or request access through a team.";
  }

  if (message.includes("admin")) {
    return "This action requires admin privileges. Contact an organization owner or repository admin.";
  }

  if (message.includes("owner")) {
    return "Only organization owners can perform this action.";
  }

  if (message.includes("member")) {
    return "You need to be a member of the organization. Ask an existing member to invite you.";
  }

  return "You don't have the required permissions. Check with your organization or repository admin to get the appropriate access level.";
}

export function getErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.body?.message as string || error.message;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return "An unexpected error occurred";
}
