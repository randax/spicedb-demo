package com.gitty.api.dto.pullrequest;

import jakarta.validation.constraints.Min;

public record UpdateBranchProtectionRequest(
        String branchPattern,

        Boolean requirePullRequest,

        @Min(value = 0, message = "Required approvals must be non-negative")
        Integer requiredApprovals,

        Boolean requireCodeOwnerApproval,

        Boolean requireStatusChecks
) {
}
