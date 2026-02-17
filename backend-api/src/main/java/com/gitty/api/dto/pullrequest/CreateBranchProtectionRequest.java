package com.gitty.api.dto.pullrequest;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CreateBranchProtectionRequest(
        @NotBlank(message = "Branch pattern is required")
        String branchPattern,

        Boolean requirePullRequest,

        @Min(value = 0, message = "Required approvals must be non-negative")
        Integer requiredApprovals,

        Boolean requireCodeOwnerApproval,

        Boolean requireStatusChecks
) {
}
