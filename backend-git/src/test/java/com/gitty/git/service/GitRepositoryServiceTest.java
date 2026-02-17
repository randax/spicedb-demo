package com.gitty.git.service;

import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class GitRepositoryServiceTest {

    @TempDir
    Path tempDir;

    private GitRepositoryService service;
    private String orgName;
    private String repoName;

    @BeforeEach
    void setUp() {
        service = new GitRepositoryService(tempDir.toString());
        orgName = "test-org";
        repoName = "test-repo";
        service.initializeRepository(UUID.randomUUID(), orgName, repoName, true);
    }

    @Nested
    @DisplayName("Nested Path File Operations")
    class NestedPathTests {

        @Test
        @DisplayName("Create file at nested path preserves existing files")
        void createFileAtNestedPathPreservesExistingFiles() {
            // Create a file at a nested path
            service.createFile(orgName, repoName, "main", "src/main/java/App.java",
                    "public class App {}", "Add App.java", "Test User", "test@gitty.local");

            // Verify the nested file exists
            GitRepositoryService.FileContent content = service.getFileContent(orgName, repoName, "main", "src/main/java/App.java");
            assertEquals("public class App {}", content.content());

            // Verify the original README.md still exists
            GitRepositoryService.FileContent readme = service.getFileContent(orgName, repoName, "main", "README.md");
            assertNotNull(readme);
            assertTrue(readme.content().contains("# " + repoName));
        }

        @Test
        @DisplayName("Create multiple files at different nested paths")
        void createMultipleFilesAtDifferentNestedPaths() {
            service.createFile(orgName, repoName, "main", "src/main/java/App.java",
                    "public class App {}", "Add App.java", "Test User", "test@gitty.local");

            service.createFile(orgName, repoName, "main", "src/test/java/AppTest.java",
                    "public class AppTest {}", "Add AppTest.java", "Test User", "test@gitty.local");

            service.createFile(orgName, repoName, "main", "docs/README.md",
                    "# Docs", "Add docs", "Test User", "test@gitty.local");

            // Verify all files exist
            GitRepositoryService.FileContent app = service.getFileContent(orgName, repoName, "main", "src/main/java/App.java");
            assertEquals("public class App {}", app.content());

            GitRepositoryService.FileContent test = service.getFileContent(orgName, repoName, "main", "src/test/java/AppTest.java");
            assertEquals("public class AppTest {}", test.content());

            GitRepositoryService.FileContent docs = service.getFileContent(orgName, repoName, "main", "docs/README.md");
            assertEquals("# Docs", docs.content());

            // Verify root README still exists
            GitRepositoryService.FileContent readme = service.getFileContent(orgName, repoName, "main", "README.md");
            assertNotNull(readme);
            assertTrue(readme.content().contains("# " + repoName));
        }

        @Test
        @DisplayName("Update file at nested path preserves sibling files")
        void updateFileAtNestedPathPreservesSiblingFiles() {
            service.createFile(orgName, repoName, "main", "src/main/java/App.java",
                    "public class App {}", "Add App.java", "Test User", "test@gitty.local");

            service.createFile(orgName, repoName, "main", "src/main/java/Helper.java",
                    "public class Helper {}", "Add Helper.java", "Test User", "test@gitty.local");

            // Update App.java
            service.updateFile(orgName, repoName, "main", "src/main/java/App.java",
                    "public class App { int x; }", "Update App.java", "Test User", "test@gitty.local");

            // Verify update took effect
            GitRepositoryService.FileContent app = service.getFileContent(orgName, repoName, "main", "src/main/java/App.java");
            assertEquals("public class App { int x; }", app.content());

            // Verify sibling file is preserved
            GitRepositoryService.FileContent helper = service.getFileContent(orgName, repoName, "main", "src/main/java/Helper.java");
            assertEquals("public class Helper {}", helper.content());

            // Verify root README still exists
            GitRepositoryService.FileContent readme = service.getFileContent(orgName, repoName, "main", "README.md");
            assertNotNull(readme);
        }

        @Test
        @DisplayName("Delete file at nested path preserves other files")
        void deleteFileAtNestedPathPreservesOtherFiles() {
            service.createFile(orgName, repoName, "main", "src/main/java/App.java",
                    "public class App {}", "Add App.java", "Test User", "test@gitty.local");

            service.createFile(orgName, repoName, "main", "src/main/java/Helper.java",
                    "public class Helper {}", "Add Helper.java", "Test User", "test@gitty.local");

            // Delete App.java
            service.deleteFile(orgName, repoName, "main", "src/main/java/App.java",
                    "Delete App.java", "Test User", "test@gitty.local");

            // Verify App.java is gone
            assertThrows(RuntimeException.class, () ->
                    service.getFileContent(orgName, repoName, "main", "src/main/java/App.java"));

            // Verify Helper.java still exists
            GitRepositoryService.FileContent helper = service.getFileContent(orgName, repoName, "main", "src/main/java/Helper.java");
            assertEquals("public class Helper {}", helper.content());

            // Verify root README still exists
            GitRepositoryService.FileContent readme = service.getFileContent(orgName, repoName, "main", "README.md");
            assertNotNull(readme);
        }

        @Test
        @DisplayName("Deeply nested path creates correct directory structure")
        void deeplyNestedPathCreatesCorrectStructure() {
            service.createFile(orgName, repoName, "main", "a/b/c/d/e/deep.txt",
                    "deep content", "Add deeply nested file", "Test User", "test@gitty.local");

            GitRepositoryService.FileContent content = service.getFileContent(orgName, repoName, "main", "a/b/c/d/e/deep.txt");
            assertEquals("deep content", content.content());

            // Verify directory listing works at intermediate levels
            List<GitRepositoryService.FileTreeEntry> rootEntries = service.listFiles(orgName, repoName, "main", "");
            List<String> rootNames = rootEntries.stream().map(GitRepositoryService.FileTreeEntry::name).toList();
            assertTrue(rootNames.contains("README.md"));
            assertTrue(rootNames.contains("a"));
        }
    }
}
