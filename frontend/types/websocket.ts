export type WebSocketEventType =
  | "PR_CREATED"
  | "PR_UPDATED"
  | "PR_MERGED"
  | "PR_CLOSED"
  | "REVIEW_SUBMITTED"
  | "REVIEW_DELETED"
  | "BRANCH_CREATED"
  | "BRANCH_DELETED"
  | "PUSH_RECEIVED";

export interface WebSocketEvent {
  type: WebSocketEventType;
  repositoryId: string;
  payload: Record<string, unknown>;
  timestamp: string;
}

export interface PRWebSocketEvent extends WebSocketEvent {
  type: "PR_CREATED" | "PR_UPDATED" | "PR_MERGED" | "PR_CLOSED";
  payload: {
    pullRequestId: string;
    prNumber: number;
    title: string;
    authorUsername: string;
    status: string;
  };
}

export interface ReviewWebSocketEvent extends WebSocketEvent {
  type: "REVIEW_SUBMITTED" | "REVIEW_DELETED";
  payload: {
    pullRequestId: string;
    reviewId: string;
    reviewerUsername: string;
    status: string;
  };
}

export interface BranchWebSocketEvent extends WebSocketEvent {
  type: "BRANCH_CREATED" | "BRANCH_DELETED";
  payload: {
    branchName: string;
    commitSha: string;
  };
}

export interface UserNotification {
  id: string;
  type: string;
  message: string;
  resourceType: string;
  resourceId: string;
  read: boolean;
  timestamp: string;
}

export interface WebSocketConnectionState {
  connected: boolean;
  reconnecting: boolean;
  error: string | null;
}
