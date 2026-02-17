package com.gitty.api.dto.pullrequest;

public record MergePullRequestRequest(
        MergeStrategy mergeStrategy
) {
    public enum MergeStrategy {
        merge,
        squash,
        rebase
    }

    public MergePullRequestRequest {
        if (mergeStrategy == null) {
            mergeStrategy = MergeStrategy.merge;
        }
    }
}
