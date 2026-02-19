package com.gitty.api.service;

import com.authzed.api.v1.PermissionsServiceGrpc;
import com.authzed.api.v1.SchemaServiceGrpc;
import com.gitty.api.dto.playground.SchemaValidationResponse;
import com.gitty.api.repository.BranchProtectionRuleRepository;
import com.gitty.api.repository.OrganizationRepository;
import com.gitty.api.repository.PlaygroundAssertionRepository;
import com.gitty.api.repository.PullRequestRepository;
import com.gitty.api.repository.RepositoryRepository;
import com.gitty.api.repository.SchemaVersionRepository;
import com.gitty.api.repository.TeamRepository;
import com.gitty.api.repository.UserRepository;
import com.gitty.api.spicedb.service.AuthorizationService;
import com.gitty.api.spicedb.service.RelationshipWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class PlaygroundServiceValidationTest {

    @Mock
    private SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub;
    @Mock
    private RelationshipWriter relationshipWriter;
    @Mock
    private AuthorizationService authorizationService;
    @Mock
    private PlaygroundAssertionRepository assertionRepository;
    @Mock
    private SchemaVersionRepository schemaVersionRepository;
    @Mock
    private PermissionsServiceGrpc.PermissionsServiceBlockingStub permissionsStub;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private TeamRepository teamRepository;
    @Mock
    private RepositoryRepository repositoryRepository;
    @Mock
    private PullRequestRepository pullRequestRepository;
    @Mock
    private BranchProtectionRuleRepository branchProtectionRuleRepository;

    private PlaygroundService playgroundService;

    @BeforeEach
    void setUp() {
        playgroundService = new PlaygroundService(
                schemaStub,
                relationshipWriter,
                authorizationService,
                assertionRepository,
                schemaVersionRepository,
                permissionsStub,
                userRepository,
                organizationRepository,
                teamRepository,
                repositoryRepository,
                pullRequestRepository,
                branchProtectionRuleRepository
        );
    }

    @Test
    @DisplayName("validateSchema accepts wildcard subject relation type user:*")
    void validateSchemaAcceptsUserWildcardType() {
        String schema = """
                definition user {}

                definition repository {
                    relation public_reader: user:*
                    permission view = public_reader
                }
                """;

        SchemaValidationResponse result = playgroundService.validateSchema(schema);

        assertTrue(result.valid(), "Expected schema to be valid, but errors were: " + result.errors());
    }

    @Test
    @DisplayName("validateSchema still rejects unknown relation type")
    void validateSchemaRejectsUnknownType() {
        String schema = """
                definition user {}

                definition repository {
                    relation reader: unknown_type
                    permission view = reader
                }
                """;

        SchemaValidationResponse result = playgroundService.validateSchema(schema);

        assertFalse(result.valid(), "Expected schema to be invalid for unknown_type");
    }

    @Test
    @DisplayName("validateSchema accepts recursive relation traversal in permissions")
    void validateSchemaAcceptsRecursiveRelationTraversal() {
        String schema = """
                definition user {}

                definition team {
                    relation child: team
                    relation member: user

                    permission effective_member = member + child->effective_member
                }
                """;

        SchemaValidationResponse result = playgroundService.validateSchema(schema);

        assertTrue(result.valid(), "Expected recursive relation traversal to be valid, but errors were: " + result.errors());
    }

    @Test
    @DisplayName("validateSchema keeps relation traversal valid when static relation targets are unresolved")
    void validateSchemaAllowsRelationTraversalWhenTargetsUnresolved() {
        String schema = """
                definition user {}

                definition team {
                    relation child:
                    relation member: user

                    permission effective_member = member + child->effective_member
                }
                """;

        SchemaValidationResponse result = playgroundService.validateSchema(schema);

        assertTrue(result.valid(), "Expected declared relation traversal to stay valid, but errors were: " + result.errors());
    }
}
