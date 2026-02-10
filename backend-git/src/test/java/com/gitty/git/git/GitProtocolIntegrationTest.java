package com.gitty.git.git;

import com.gitty.git.entity.BranchProtectionRule;
import com.gitty.git.entity.Organization;
import com.gitty.git.entity.User;
import com.gitty.git.exception.GitPermissionException;
import com.gitty.git.repository.BranchProtectionRuleRepository;
import com.gitty.git.repository.OrganizationRepository;
import com.gitty.git.repository.RepositoryRepository;
import com.gitty.git.service.GitRepositoryService;
import com.gitty.git.spicedb.model.AuthorizationDecision;
import com.gitty.git.spicedb.service.AuthorizationService;
import jakarta.servlet.http.HttpServletRequest;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.transport.ReceiveCommand;
import org.eclipse.jgit.transport.ReceivePack;
import org.eclipse.jgit.transport.ServiceMayNotContinueException;
import org.eclipse.jgit.transport.UploadPack;
import org.eclipse.jgit.transport.resolver.ServiceNotAuthorizedException;
import org.eclipse.jgit.transport.resolver.ServiceNotEnabledException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GitProtocolIntegrationTest {

    @Mock
    private AuthorizationService authorizationService;

    @Mock
    private RepositoryRepository repositoryRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private BranchProtectionRuleRepository branchProtectionRuleRepository;

    @Mock
    private GitRepositoryService gitRepositoryService;

    @Mock
    private HttpServletRequest request;

    private User testUser;
    private UUID repoId;
    private UUID orgId;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        testUser = createTestUser();
        repoId = UUID.randomUUID();
        orgId = UUID.randomUUID();
        setAuthenticatedUser(testUser);
    }

    @Nested
    @DisplayName("UploadPack Authorization (Clone/Fetch)")
    class UploadPackAuthorizationTests {

        private AuthorizingUploadPackFactory uploadPackFactory;

        @BeforeEach
        void setUp() {
            uploadPackFactory = new AuthorizingUploadPackFactory(authorizationService);
        }

        @Test
        @DisplayName("Clone with pull permission succeeds")
        void cloneWithPullPermissionSucceeds() throws ServiceNotAuthorizedException, ServiceNotEnabledException {
            when(request.getAttribute("gitty.repoId")).thenReturn(repoId.toString());
            when(authorizationService.check(testUser.getId().toString(), "pull", "repository", repoId.toString()))
                    .thenReturn(allowedDecision("pull"));

            org.eclipse.jgit.lib.Repository mockRepo = mock(org.eclipse.jgit.lib.Repository.class);

            var uploadPack = uploadPackFactory.create(request, mockRepo);

            assertNotNull(uploadPack);
            verify(authorizationService).check(testUser.getId().toString(), "pull", "repository", repoId.toString());
        }

        @Test
        @DisplayName("Clone without pull permission is denied")
        void cloneWithoutPullPermissionIsDenied() {
            when(request.getAttribute("gitty.repoId")).thenReturn(repoId.toString());
            when(authorizationService.check(testUser.getId().toString(), "pull", "repository", repoId.toString()))
                    .thenReturn(deniedDecision("pull"));

            org.eclipse.jgit.lib.Repository mockRepo = mock(org.eclipse.jgit.lib.Repository.class);

            assertThrows(ServiceNotAuthorizedException.class, () ->
                    uploadPackFactory.create(request, mockRepo));
        }
    }

    @Nested
    @DisplayName("ReceivePack Authorization (Push)")
    class ReceivePackAuthorizationTests {

        private AuthorizingReceivePackFactory receivePackFactory;

        @BeforeEach
        void setUp() {
            receivePackFactory = new AuthorizingReceivePackFactory(authorizationService, branchProtectionRuleRepository);
        }

        @Test
        @DisplayName("Push with push permission succeeds")
        void pushWithPushPermissionSucceeds() throws ServiceNotAuthorizedException, ServiceNotEnabledException {
            when(request.getAttribute("gitty.repoId")).thenReturn(repoId.toString());
            when(authorizationService.check(testUser.getId().toString(), "push", "repository", repoId.toString()))
                    .thenReturn(allowedDecision("push"));

            org.eclipse.jgit.lib.Repository mockRepo = mock(org.eclipse.jgit.lib.Repository.class);
            when(mockRepo.getDirectory()).thenReturn(new java.io.File("/tmp/test-repo.git"));

            var receivePack = receivePackFactory.create(request, mockRepo);

            assertNotNull(receivePack);
            verify(authorizationService).check(testUser.getId().toString(), "push", "repository", repoId.toString());
        }

        @Test
        @DisplayName("Push without push permission is denied")
        void pushWithoutPushPermissionIsDenied() {
            when(request.getAttribute("gitty.repoId")).thenReturn(repoId.toString());
            when(authorizationService.check(testUser.getId().toString(), "push", "repository", repoId.toString()))
                    .thenReturn(deniedDecision("push"));

            org.eclipse.jgit.lib.Repository mockRepo = mock(org.eclipse.jgit.lib.Repository.class);

            assertThrows(ServiceNotAuthorizedException.class, () ->
                    receivePackFactory.create(request, mockRepo));
        }
    }

    @Nested
    @DisplayName("Repository Resolver")
    class RepositoryResolverTests {

        private RepositoryResolver resolver;

        @BeforeEach
        void setUp() {
            resolver = new RepositoryResolver(gitRepositoryService, repositoryRepository, organizationRepository);
        }

        @Test
        @DisplayName("Valid repository path resolves successfully")
        void validRepositoryPathResolves() throws Exception {
            Organization org = new Organization();
            org.setId(orgId);
            org.setName("test-org");

            com.gitty.git.entity.Repository dbRepo = new com.gitty.git.entity.Repository();
            dbRepo.setId(repoId);
            dbRepo.setName("test-repo");
            dbRepo.setOrganization(org);

            when(request.getRequestURI()).thenReturn("/test-org/test-repo.git/info/refs");
            when(organizationRepository.findByName("test-org")).thenReturn(Optional.of(org));
            when(repositoryRepository.findByOrganizationIdAndName(orgId, "test-repo")).thenReturn(Optional.of(dbRepo));

            org.eclipse.jgit.lib.Repository mockGitRepo = mock(org.eclipse.jgit.lib.Repository.class);
            when(gitRepositoryService.openRepository("test-org", "test-repo")).thenReturn(mockGitRepo);

            var result = resolver.open(request, "test-org/test-repo.git");

            assertNotNull(result);
            verify(request).setAttribute("gitty.repoId", repoId.toString());
        }

        @Test
        @DisplayName("Non-existent organization throws RepositoryNotFoundException")
        void nonExistentOrgThrowsNotFound() {
            when(request.getRequestURI()).thenReturn("/unknown-org/test-repo.git/info/refs");
            when(organizationRepository.findByName("unknown-org")).thenReturn(Optional.empty());

            assertThrows(org.eclipse.jgit.errors.RepositoryNotFoundException.class, () ->
                    resolver.open(request, "unknown-org/test-repo.git"));
        }

        @Test
        @DisplayName("Non-existent repository throws RepositoryNotFoundException")
        void nonExistentRepoThrowsNotFound() {
            Organization org = new Organization();
            org.setId(orgId);
            org.setName("test-org");

            when(request.getRequestURI()).thenReturn("/test-org/unknown-repo.git/info/refs");
            when(organizationRepository.findByName("test-org")).thenReturn(Optional.of(org));
            when(repositoryRepository.findByOrganizationIdAndName(orgId, "unknown-repo")).thenReturn(Optional.empty());

            assertThrows(org.eclipse.jgit.errors.RepositoryNotFoundException.class, () ->
                    resolver.open(request, "test-org/unknown-repo.git"));
        }
    }

    @Nested
    @DisplayName("Git Path Resolver")
    class GitPathResolverTests {

        @Test
        @DisplayName("Parses standard git path correctly")
        void parsesStandardGitPath() {
            String[] result = GitPathResolver.parseRepositoryPath("/my-org/my-repo.git/info/refs");
            assertNotNull(result);
            assertEquals("my-org", result[0]);
            assertEquals("my-repo", result[1]);
        }

        @Test
        @DisplayName("Returns null for invalid path")
        void returnsNullForInvalidPath() {
            assertNull(GitPathResolver.parseRepositoryPath(null));
            assertNull(GitPathResolver.parseRepositoryPath(""));
            assertNull(GitPathResolver.parseRepositoryPath("/single"));
        }
    }

    @Nested
    @DisplayName("PreReceiveHook Authorization (Branch Protection)")
    class PreReceiveHookAuthorizationTests {

        @Test
        @DisplayName("Push to protected branch is denied when SpiceDB denies push_restricted")
        void pushToProtectedBranchDeniedBySpiceDB() {
            UUID ruleId = UUID.randomUUID();
            BranchProtectionRule rule = BranchProtectionRule.builder()
                    .id(ruleId)
                    .branchPattern("main")
                    .build();

            when(branchProtectionRuleRepository.findByRepositoryId(UUID.fromString(repoId.toString())))
                    .thenReturn(List.of(rule));
            when(authorizationService.check(testUser.getId().toString(), "push_restricted", "branch", ruleId.toString()))
                    .thenReturn(deniedBranchDecision("push_restricted", ruleId.toString()));

            LoggingPreReceiveHook hook = new LoggingPreReceiveHook(
                    testUser, repoId.toString(), authorizationService, branchProtectionRuleRepository);

            ReceivePack rp = mock(ReceivePack.class);
            ObjectId oldId = ObjectId.fromString("0000000000000000000000000000000000000001");
            ObjectId newId = ObjectId.fromString("0000000000000000000000000000000000000002");
            ReceiveCommand cmd = new ReceiveCommand(oldId, newId, "refs/heads/main");

            hook.onPreReceive(rp, List.of(cmd));

            assertEquals(ReceiveCommand.Result.REJECTED_OTHER_REASON, cmd.getResult());
            verify(authorizationService).check(testUser.getId().toString(), "push_restricted", "branch", ruleId.toString());
        }

        @Test
        @DisplayName("Push to protected branch is allowed when SpiceDB grants push_restricted")
        void pushToProtectedBranchAllowedBySpiceDB() {
            UUID ruleId = UUID.randomUUID();
            BranchProtectionRule rule = BranchProtectionRule.builder()
                    .id(ruleId)
                    .branchPattern("main")
                    .build();

            when(branchProtectionRuleRepository.findByRepositoryId(UUID.fromString(repoId.toString())))
                    .thenReturn(List.of(rule));
            when(authorizationService.check(testUser.getId().toString(), "push_restricted", "branch", ruleId.toString()))
                    .thenReturn(allowedBranchDecision("push_restricted", ruleId.toString()));

            LoggingPreReceiveHook hook = new LoggingPreReceiveHook(
                    testUser, repoId.toString(), authorizationService, branchProtectionRuleRepository);

            ReceivePack rp = mock(ReceivePack.class);
            ObjectId oldId = ObjectId.fromString("0000000000000000000000000000000000000001");
            ObjectId newId = ObjectId.fromString("0000000000000000000000000000000000000002");
            ReceiveCommand cmd = new ReceiveCommand(oldId, newId, "refs/heads/main");

            hook.onPreReceive(rp, List.of(cmd));

            assertEquals(ReceiveCommand.Result.NOT_ATTEMPTED, cmd.getResult());
        }

        @Test
        @DisplayName("Push to unprotected branch is not checked against SpiceDB branch permissions")
        void pushToUnprotectedBranchSkipsBranchCheck() {
            when(branchProtectionRuleRepository.findByRepositoryId(UUID.fromString(repoId.toString())))
                    .thenReturn(Collections.emptyList());

            LoggingPreReceiveHook hook = new LoggingPreReceiveHook(
                    testUser, repoId.toString(), authorizationService, branchProtectionRuleRepository);

            ReceivePack rp = mock(ReceivePack.class);
            ObjectId oldId = ObjectId.fromString("0000000000000000000000000000000000000001");
            ObjectId newId = ObjectId.fromString("0000000000000000000000000000000000000002");
            ReceiveCommand cmd = new ReceiveCommand(oldId, newId, "refs/heads/feature-branch");

            hook.onPreReceive(rp, List.of(cmd));

            assertEquals(ReceiveCommand.Result.NOT_ATTEMPTED, cmd.getResult());
            verify(authorizationService, never()).check(any(), eq("push_restricted"), eq("branch"), any());
        }

        @Test
        @DisplayName("Delete of protected branch checks delete_restricted permission")
        void deleteProtectedBranchChecksDeleteRestricted() {
            UUID ruleId = UUID.randomUUID();
            BranchProtectionRule rule = BranchProtectionRule.builder()
                    .id(ruleId)
                    .branchPattern("main")
                    .build();

            when(branchProtectionRuleRepository.findByRepositoryId(UUID.fromString(repoId.toString())))
                    .thenReturn(List.of(rule));
            when(authorizationService.check(testUser.getId().toString(), "delete_restricted", "branch", ruleId.toString()))
                    .thenReturn(deniedBranchDecision("delete_restricted", ruleId.toString()));

            LoggingPreReceiveHook hook = new LoggingPreReceiveHook(
                    testUser, repoId.toString(), authorizationService, branchProtectionRuleRepository);

            ReceivePack rp = mock(ReceivePack.class);
            ObjectId oldId = ObjectId.fromString("0000000000000000000000000000000000000001");
            ObjectId newId = ObjectId.zeroId();
            ReceiveCommand cmd = new ReceiveCommand(oldId, newId, "refs/heads/main");

            hook.onPreReceive(rp, List.of(cmd));

            assertEquals(ReceiveCommand.Result.REJECTED_OTHER_REASON, cmd.getResult());
            verify(authorizationService).check(testUser.getId().toString(), "delete_restricted", "branch", ruleId.toString());
        }
    }

    @Nested
    @DisplayName("PreUploadHook Authorization")
    class PreUploadHookAuthorizationTests {

        @Test
        @DisplayName("Fetch denied when SpiceDB denies pull in hook")
        void fetchDeniedWhenPullDenied() {
            when(authorizationService.check(testUser.getId().toString(), "pull", "repository", repoId.toString()))
                    .thenReturn(deniedDecision("pull"));

            LoggingPreUploadHook hook = new LoggingPreUploadHook(
                    testUser, repoId.toString(), authorizationService);

            UploadPack up = mock(UploadPack.class);

            assertThrows(ServiceMayNotContinueException.class, () ->
                    hook.onBeginNegotiateRound(up, Collections.emptyList(), 0));
        }

        @Test
        @DisplayName("Fetch allowed when SpiceDB grants pull in hook")
        void fetchAllowedWhenPullGranted() {
            when(authorizationService.check(testUser.getId().toString(), "pull", "repository", repoId.toString()))
                    .thenReturn(allowedDecision("pull"));

            LoggingPreUploadHook hook = new LoggingPreUploadHook(
                    testUser, repoId.toString(), authorizationService);

            UploadPack up = mock(UploadPack.class);

            assertDoesNotThrow(() -> hook.onBeginNegotiateRound(up, Collections.emptyList(), 0));
        }
    }

    @Nested
    @DisplayName("Git Permission Exception")
    class GitPermissionExceptionTests {

        @Test
        @DisplayName("Exception produces git-client-friendly message")
        void exceptionProducesGitFriendlyMessage() {
            AuthorizationDecision decision = deniedDecision("push");
            GitPermissionException ex = new GitPermissionException(decision);

            String message = ex.getGitClientMessage();
            assertTrue(message.contains("Permission denied"));
            assertTrue(message.contains("push"));
            assertTrue(message.contains("repository"));
        }
    }

    private User createTestUser() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setZitadelId("zitadel-test-123");
        user.setUsername("testuser");
        user.setEmail("test@gitty.local");
        user.setDisplayName("Test User");
        return user;
    }

    private void setAuthenticatedUser(User user) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private AuthorizationDecision allowedDecision(String permission) {
        return AuthorizationDecision.builder()
                .allowed(true)
                .reason("Permission granted via SpiceDB relationship resolution")
                .durationMs(5)
                .subjectId(testUser.getId().toString())
                .permission(permission)
                .resourceType("repository")
                .resourceId(repoId.toString())
                .build();
    }

    private AuthorizationDecision deniedDecision(String permission) {
        return AuthorizationDecision.builder()
                .allowed(false)
                .reason("No relationship path found")
                .durationMs(5)
                .subjectId(testUser.getId().toString())
                .permission(permission)
                .resourceType("repository")
                .resourceId(repoId.toString())
                .build();
    }

    private AuthorizationDecision allowedBranchDecision(String permission, String branchResourceId) {
        return AuthorizationDecision.builder()
                .allowed(true)
                .reason("Permission granted via SpiceDB relationship resolution")
                .durationMs(5)
                .subjectId(testUser.getId().toString())
                .permission(permission)
                .resourceType("branch")
                .resourceId(branchResourceId)
                .build();
    }

    private AuthorizationDecision deniedBranchDecision(String permission, String branchResourceId) {
        return AuthorizationDecision.builder()
                .allowed(false)
                .reason("No relationship path found for branch protection")
                .durationMs(5)
                .subjectId(testUser.getId().toString())
                .permission(permission)
                .resourceType("branch")
                .resourceId(branchResourceId)
                .build();
    }
}
