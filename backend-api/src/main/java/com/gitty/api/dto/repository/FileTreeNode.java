package com.gitty.api.dto.repository;

public record FileTreeNode(
        String name,
        String path,
        FileType type,
        Long size,
        String lastCommitMessage,
        String lastCommitDate
) {
    public enum FileType {
        FILE,
        DIRECTORY
    }
}
