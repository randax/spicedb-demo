package com.gitty.api.service;

import com.gitty.api.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class CodeOwnersParser {

    private static final Logger log = LoggerFactory.getLogger(CodeOwnersParser.class);

    private final GitRepositoryService gitRepositoryService;

    public CodeOwnersParser(GitRepositoryService gitRepositoryService) {
        this.gitRepositoryService = gitRepositoryService;
    }

    /**
     * Parse the CODEOWNERS file from a repository.
     * Looks for CODEOWNERS in the repository root or .github/ directory.
     *
     * @return Map of file pattern to list of owner references (e.g., @org/team-name, @username)
     */
    public Map<String, List<String>> parseCodeOwners(String orgName, String repoName, String ref) {
        log.debug("Parsing CODEOWNERS: org={}, repo={}, ref={}", orgName, repoName, ref);

        String content = readCodeOwnersFile(orgName, repoName, ref);
        if (content == null) {
            log.debug("No CODEOWNERS file found for {}/{}", orgName, repoName);
            return Map.of();
        }

        return parseContent(content);
    }

    private String readCodeOwnersFile(String orgName, String repoName, String ref) {
        // Try root CODEOWNERS first, then .github/CODEOWNERS
        String[] paths = {"CODEOWNERS", ".github/CODEOWNERS"};

        for (String path : paths) {
            try {
                var fileContent = gitRepositoryService.getFileContent(orgName, repoName, ref, path);
                if (fileContent != null && fileContent.content() != null) {
                    log.debug("Found CODEOWNERS at: {}", path);
                    return fileContent.content();
                }
            } catch (NotFoundException e) {
                // File not found at this path, try next
            }
        }
        return null;
    }

    /**
     * Parse CODEOWNERS file content into a map of patterns to owners.
     */
    Map<String, List<String>> parseContent(String content) {
        Map<String, List<String>> codeOwners = new LinkedHashMap<>();

        for (String line : content.split("\n")) {
            String trimmed = line.trim();

            // Skip comments and empty lines
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }

            String[] parts = trimmed.split("\\s+");
            if (parts.length < 2) {
                continue;
            }

            String pattern = parts[0];
            List<String> owners = new ArrayList<>();
            for (int i = 1; i < parts.length; i++) {
                if (parts[i].startsWith("#")) {
                    break; // Inline comment
                }
                owners.add(parts[i]);
            }

            if (!owners.isEmpty()) {
                codeOwners.put(pattern, owners);
            }
        }

        return codeOwners;
    }

    /**
     * Get all owner references for a set of changed files.
     *
     * @param codeOwners  parsed CODEOWNERS map
     * @param changedFiles list of changed file paths
     * @return set of owner references that own any of the changed files
     */
    public Set<String> getOwnersForFiles(Map<String, List<String>> codeOwners, List<String> changedFiles) {
        Set<String> owners = new LinkedHashSet<>();

        for (String file : changedFiles) {
            // Later rules override earlier ones in CODEOWNERS, so we iterate in order
            // and the last matching rule wins
            List<String> fileOwners = null;
            for (Map.Entry<String, List<String>> entry : codeOwners.entrySet()) {
                if (matchesPattern(entry.getKey(), file)) {
                    fileOwners = entry.getValue();
                }
            }
            if (fileOwners != null) {
                owners.addAll(fileOwners);
            }
        }

        return owners;
    }

    /**
     * Check if a file path matches a CODEOWNERS pattern.
     * Supports: exact match, wildcard *, directory patterns like /docs/*, and extension patterns like *.java
     */
    boolean matchesPattern(String pattern, String filePath) {
        // Normalize: remove leading slash for comparison
        String normalizedPattern = pattern.startsWith("/") ? pattern.substring(1) : pattern;
        String normalizedFile = filePath.startsWith("/") ? filePath.substring(1) : filePath;

        // Convert CODEOWNERS glob pattern to regex
        String regex = globToRegex(normalizedPattern);

        try {
            return Pattern.matches(regex, normalizedFile);
        } catch (Exception e) {
            log.warn("Invalid CODEOWNERS pattern: {}", pattern);
            return false;
        }
    }

    private String globToRegex(String glob) {
        StringBuilder regex = new StringBuilder();

        // If pattern ends with /, it matches all files under that directory
        if (glob.endsWith("/")) {
            glob = glob + "**";
        }

        for (int i = 0; i < glob.length(); i++) {
            char c = glob.charAt(i);
            switch (c) {
                case '*':
                    if (i + 1 < glob.length() && glob.charAt(i + 1) == '*') {
                        // ** matches everything including /
                        regex.append(".*");
                        i++; // Skip second *
                        // Skip following / if present
                        if (i + 1 < glob.length() && glob.charAt(i + 1) == '/') {
                            i++;
                        }
                    } else {
                        // * matches everything except /
                        regex.append("[^/]*");
                    }
                    break;
                case '?':
                    regex.append("[^/]");
                    break;
                case '.':
                    regex.append("\\.");
                    break;
                case '\\':
                    regex.append("\\\\");
                    break;
                default:
                    regex.append(c);
                    break;
            }
        }

        // If the pattern doesn't contain a /, it can match at any directory level
        if (!glob.contains("/")) {
            return "(.*/)?(" + regex + ")";
        }

        return regex.toString();
    }

    /**
     * Check if an owner reference is a team reference (e.g., @org/team-name).
     */
    public boolean isTeamReference(String owner) {
        return owner.startsWith("@") && owner.contains("/");
    }

    /**
     * Check if an owner reference is a user reference (e.g., @username).
     */
    public boolean isUserReference(String owner) {
        return owner.startsWith("@") && !owner.contains("/");
    }

    /**
     * Extract the team name from a team reference (e.g., @org/backend-team -> backend-team).
     */
    public String extractTeamName(String teamReference) {
        if (!isTeamReference(teamReference)) {
            throw new IllegalArgumentException("Not a team reference: " + teamReference);
        }
        return teamReference.substring(teamReference.indexOf('/') + 1);
    }

    /**
     * Extract the username from a user reference (e.g., @alice -> alice).
     */
    public String extractUsername(String userReference) {
        if (!isUserReference(userReference)) {
            throw new IllegalArgumentException("Not a user reference: " + userReference);
        }
        return userReference.substring(1);
    }
}
