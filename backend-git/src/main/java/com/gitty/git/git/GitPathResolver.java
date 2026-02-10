package com.gitty.git.git;

import org.springframework.stereotype.Component;

@Component
public class GitPathResolver {

    /**
     * Parses the repository path from a git request URI.
     * Expected format: /{orgName}/{repoName}.git/...
     *
     * @param requestUri the full request URI
     * @return a String array with [orgName, repoName] or null if parsing fails
     */
    public static String[] parseRepositoryPath(String requestUri) {
        if (requestUri == null || requestUri.isEmpty()) {
            return null;
        }

        // Remove leading slash
        String path = requestUri.startsWith("/") ? requestUri.substring(1) : requestUri;

        // Split by slash
        String[] parts = path.split("/");
        if (parts.length < 2) {
            return null;
        }

        String orgName = parts[0];
        String repoWithGit = parts[1];

        // Remove .git suffix
        String repoName;
        if (repoWithGit.endsWith(".git")) {
            repoName = repoWithGit.substring(0, repoWithGit.length() - 4);
        } else {
            repoName = repoWithGit;
        }

        if (orgName.isEmpty() || repoName.isEmpty()) {
            return null;
        }

        return new String[]{orgName, repoName};
    }
}
