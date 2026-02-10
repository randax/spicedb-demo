package com.gitty.git.dto;

public record FileTreeNode(
        String name,
        String path,
        String type,
        Long size,
        String sha,
        String mode
) {
}
