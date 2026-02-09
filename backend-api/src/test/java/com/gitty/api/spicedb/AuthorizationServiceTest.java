package com.gitty.api.spicedb;

import com.gitty.api.spicedb.model.AuthorizationDecision;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import com.gitty.api.spicedb.service.AuthorizationService;
import com.gitty.api.spicedb.service.RelationshipWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class AuthorizationServiceTest {

    private static final String SPICEDB_PRESHARED_KEY = "testkey";

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("gitty_test")
            .withUsername("test")
            .withPassword("test");

    @Container
    static GenericContainer<?> spicedb = new GenericContainer<>("authzed/spicedb:latest")
            .withExposedPorts(50051)
            .withCommand("serve", "--grpc-preshared-key=" + SPICEDB_PRESHARED_KEY, "--datastore-engine=memory")
            .waitingFor(Wait.forLogMessage(".*grpc server started serving.*", 1));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spicedb.endpoint", () -> spicedb.getHost() + ":" + spicedb.getMappedPort(50051));
        registry.add("spicedb.preshared-key", () -> SPICEDB_PRESHARED_KEY);
    }

    @Autowired
    private AuthorizationService authorizationService;

    @Autowired
    private RelationshipWriter relationshipWriter;

    @BeforeEach
    void setUp() {
        // Write foundational relationships for test scenarios
        List<SpiceDBRelationship> relationships = List.of(
                // Organization: acme
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("alice")
                        .relation("owner").resourceType("organization").resourceId("acme")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("bob")
                        .relation("admin").resourceType("organization").resourceId("acme")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("charlie")
                        .relation("member").resourceType("organization").resourceId("acme")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("diana")
                        .relation("billing").resourceType("organization").resourceId("acme")
                        .build(),

                // Team hierarchy: platform -> backend -> api
                SpiceDBRelationship.builder()
                        .subjectType("organization").subjectId("acme")
                        .relation("organization").resourceType("team").resourceId("platform")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("eve")
                        .relation("member").resourceType("team").resourceId("platform")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("organization").subjectId("acme")
                        .relation("organization").resourceType("team").resourceId("backend")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("team").subjectId("platform")
                        .relation("child").resourceType("team").resourceId("backend")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("frank")
                        .relation("member").resourceType("team").resourceId("backend")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("organization").subjectId("acme")
                        .relation("organization").resourceType("team").resourceId("api")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("team").subjectId("backend")
                        .relation("child").resourceType("team").resourceId("api")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("grace")
                        .relation("member").resourceType("team").resourceId("api")
                        .build(),

                // Repository: acme/web-app
                SpiceDBRelationship.builder()
                        .subjectType("organization").subjectId("acme")
                        .relation("organization").resourceType("repository").resourceId("web-app")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("bob")
                        .relation("admin").resourceType("repository").resourceId("web-app")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("charlie")
                        .relation("write").resourceType("repository").resourceId("web-app")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("diana")
                        .relation("read").resourceType("repository").resourceId("web-app")
                        .build(),

                // Pull request: PR #1 on web-app
                SpiceDBRelationship.builder()
                        .subjectType("repository").subjectId("web-app")
                        .relation("repository").resourceType("pull_request").resourceId("pr-1")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("charlie")
                        .relation("author").resourceType("pull_request").resourceId("pr-1")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("bob")
                        .relation("reviewer").resourceType("pull_request").resourceId("pr-1")
                        .build(),

                // Branch protection: main branch on web-app
                SpiceDBRelationship.builder()
                        .subjectType("repository").subjectId("web-app")
                        .relation("repository").resourceType("branch").resourceId("web-app-main")
                        .build(),
                SpiceDBRelationship.builder()
                        .subjectType("user").subjectId("bob")
                        .relation("allowed_pusher").resourceType("branch").resourceId("web-app-main")
                        .build()
        );

        relationshipWriter.write(relationships);
    }

    @Nested
    @DisplayName("Organization Role Checks")
    class OrganizationRoleChecks {

        @Test
        @DisplayName("Owner can view organization")
        void ownerCanViewOrganization() {
            AuthorizationDecision decision = authorizationService.check("alice", "view", "organization", "acme");
            assertTrue(decision.isAllowed());
            assertNotNull(decision.getReason());
            assertTrue(decision.getDurationMs() >= 0);
        }

        @Test
        @DisplayName("Owner can create team")
        void ownerCanCreateTeam() {
            AuthorizationDecision decision = authorizationService.check("alice", "create_team", "organization", "acme");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Admin can invite member")
        void adminCanInviteMember() {
            AuthorizationDecision decision = authorizationService.check("bob", "invite_member", "organization", "acme");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Member can view but not create team")
        void memberCanViewButNotCreateTeam() {
            AuthorizationDecision viewDecision = authorizationService.check("charlie", "view", "organization", "acme");
            assertTrue(viewDecision.isAllowed());

            AuthorizationDecision createDecision = authorizationService.check("charlie", "create_team", "organization", "acme");
            assertFalse(createDecision.isAllowed());
        }

        @Test
        @DisplayName("Billing user can manage billing")
        void billingCanManageBilling() {
            AuthorizationDecision decision = authorizationService.check("diana", "manage_billing", "organization", "acme");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Unknown user cannot view organization")
        void unknownUserCannotViewOrganization() {
            AuthorizationDecision decision = authorizationService.check("unknown", "view", "organization", "acme");
            assertFalse(decision.isAllowed());
        }
    }

    @Nested
    @DisplayName("Nested Team Membership")
    class NestedTeamMembership {

        @Test
        @DisplayName("Direct team member has effective membership")
        void directMemberHasEffectiveMembership() {
            AuthorizationDecision decision = authorizationService.check("grace", "view", "team", "api");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Parent team member has effective membership via nesting (2 levels)")
        void parentTeamMemberHasMembershipTwoLevels() {
            // frank is member of backend, which is child of api's parent (backend)
            // Actually: frank is in backend, backend is child of... let me check:
            // backend has child: platform. api has child: backend.
            // So frank (member of backend) should be effective_member of api (since backend is child of api)
            AuthorizationDecision decision = authorizationService.check("frank", "view", "team", "api");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Grandparent team member has effective membership via nesting (3 levels)")
        void grandparentTeamMemberHasMembershipThreeLevels() {
            // eve is member of platform, platform is child of backend, backend is child of api
            // So eve should be effective_member of api via: platform->backend->api
            AuthorizationDecision decision = authorizationService.check("eve", "view", "team", "api");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Org admin can manage team")
        void orgAdminCanManageTeam() {
            AuthorizationDecision decision = authorizationService.check("bob", "manage", "team", "api");
            assertTrue(decision.isAllowed());
        }
    }

    @Nested
    @DisplayName("Repository Permissions")
    class RepositoryPermissions {

        @Test
        @DisplayName("Repo admin can push")
        void repoAdminCanPush() {
            AuthorizationDecision decision = authorizationService.check("bob", "push", "repository", "web-app");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Writer can push but not delete")
        void writerCanPushButNotDelete() {
            assertTrue(authorizationService.check("charlie", "push", "repository", "web-app").isAllowed());
            assertFalse(authorizationService.check("charlie", "delete", "repository", "web-app").isAllowed());
        }

        @Test
        @DisplayName("Reader can pull but not push")
        void readerCanPullButNotPush() {
            assertTrue(authorizationService.check("diana", "pull", "repository", "web-app").isAllowed());
            assertFalse(authorizationService.check("diana", "push", "repository", "web-app").isAllowed());
        }

        @Test
        @DisplayName("Org owner can delete repository")
        void orgOwnerCanDeleteRepository() {
            AuthorizationDecision decision = authorizationService.check("alice", "delete", "repository", "web-app");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Org member can pull via organization membership")
        void orgMemberCanPull() {
            AuthorizationDecision decision = authorizationService.check("charlie", "pull", "repository", "web-app");
            assertTrue(decision.isAllowed());
        }
    }

    @Nested
    @DisplayName("Pull Request Permissions")
    class PullRequestPermissions {

        @Test
        @DisplayName("Author cannot approve their own PR")
        void authorCannotApprovePR() {
            AuthorizationDecision decision = authorizationService.check("charlie", "approve", "pull_request", "pr-1");
            assertFalse(decision.isAllowed());
        }

        @Test
        @DisplayName("Writer who is not author can approve PR")
        void nonAuthorWriterCanApprovePR() {
            // bob has write access to web-app and is not the author
            AuthorizationDecision decision = authorizationService.check("bob", "approve", "pull_request", "pr-1");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Author can close their PR")
        void authorCanClosePR() {
            AuthorizationDecision decision = authorizationService.check("charlie", "close", "pull_request", "pr-1");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Repo admin can close any PR")
        void repoAdminCanClosePR() {
            AuthorizationDecision decision = authorizationService.check("bob", "close", "pull_request", "pr-1");
            assertTrue(decision.isAllowed());
        }
    }

    @Nested
    @DisplayName("Branch Protection")
    class BranchProtection {

        @Test
        @DisplayName("Allowed pusher can push to restricted branch")
        void allowedPusherCanPush() {
            AuthorizationDecision decision = authorizationService.check("bob", "push_restricted", "branch", "web-app-main");
            assertTrue(decision.isAllowed());
        }

        @Test
        @DisplayName("Non-allowed user cannot push to restricted branch")
        void nonAllowedUserCannotPushRestricted() {
            AuthorizationDecision decision = authorizationService.check("charlie", "push_restricted", "branch", "web-app-main");
            assertFalse(decision.isAllowed());
        }

        @Test
        @DisplayName("Writer can push to unrestricted branch")
        void writerCanPushUnrestricted() {
            AuthorizationDecision decision = authorizationService.check("charlie", "push_unrestricted", "branch", "web-app-main");
            assertTrue(decision.isAllowed());
        }
    }

    @Nested
    @DisplayName("Bulk Operations")
    class BulkOperations {

        @Test
        @DisplayName("Bulk check returns results for all resources")
        void bulkCheckReturnsAllResults() {
            Map<String, AuthorizationDecision> results = authorizationService.checkBulk(
                    "bob", "view", "organization", List.of("acme", "nonexistent"));

            assertEquals(2, results.size());
            assertTrue(results.get("acme").isAllowed());
            assertFalse(results.get("nonexistent").isAllowed());
        }
    }

    @Nested
    @DisplayName("List Authorized")
    class ListAuthorized {

        @Test
        @DisplayName("List authorized organizations for user")
        void listAuthorizedOrganizations() {
            List<String> orgs = authorizationService.listAuthorized("alice", "view", "organization");
            assertTrue(orgs.contains("acme"));
        }
    }

    @Nested
    @DisplayName("Authorization Decision Metadata")
    class DecisionMetadata {

        @Test
        @DisplayName("Decision includes timing information")
        void decisionIncludesTiming() {
            AuthorizationDecision decision = authorizationService.check("alice", "view", "organization", "acme");
            assertTrue(decision.getDurationMs() >= 0);
        }

        @Test
        @DisplayName("Denied decision includes reason")
        void deniedDecisionIncludesReason() {
            AuthorizationDecision decision = authorizationService.check("unknown", "view", "organization", "acme");
            assertFalse(decision.isAllowed());
            assertNotNull(decision.getDenialReason());
            assertFalse(decision.getDenialReason().isBlank());
        }
    }
}
