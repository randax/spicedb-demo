package com.gitty.api.service;

import com.gitty.api.dto.debug.RelationshipGraphResponse;
import com.gitty.api.entity.BranchProtectionRule;
import com.gitty.api.entity.Organization;
import com.gitty.api.entity.PullRequest;
import com.gitty.api.entity.Repository;
import com.gitty.api.entity.Team;
import com.gitty.api.entity.User;
import com.gitty.api.repository.BranchProtectionRuleRepository;
import com.gitty.api.repository.OrganizationRepository;
import com.gitty.api.repository.PullRequestRepository;
import com.gitty.api.repository.RepositoryRepository;
import com.gitty.api.repository.TeamRepository;
import com.gitty.api.repository.UserRepository;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import com.gitty.api.spicedb.service.RelationshipWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelationshipGraphServiceTest {

    @Mock
    private RelationshipWriter relationshipWriter;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private RepositoryRepository repositoryRepository;

    @Mock
    private PullRequestRepository pullRequestRepository;

    @Mock
    private BranchProtectionRuleRepository branchProtectionRuleRepository;

    private RelationshipGraphService relationshipGraphService;

    @BeforeEach
    void setUp() {
        relationshipGraphService = new RelationshipGraphService(
                relationshipWriter,
                userRepository,
                teamRepository,
                organizationRepository,
                repositoryRepository,
                pullRequestRepository,
                branchProtectionRuleRepository
        );
    }

    @Test
    @DisplayName("Requested subject controls highlighted path")
    void requestedSubjectControlsHighlightedPath() {
        UUID repoId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID subjectUserId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();

        List<SpiceDBRelationship> repoRelationships = List.of(
                SpiceDBRelationship.builder()
                        .resourceType("repository")
                        .resourceId(repoId.toString())
                        .relation("read")
                        .subjectType("team")
                        .subjectId(teamId.toString())
                        .subjectRelation("effective_member")
                        .build()
        );

        List<SpiceDBRelationship> teamRelationships = List.of(
                SpiceDBRelationship.builder()
                        .resourceType("team")
                        .resourceId(teamId.toString())
                        .relation("member")
                        .subjectType("user")
                        .subjectId(subjectUserId.toString())
                        .build()
        );

        when(relationshipWriter.readRelationships("repository", repoId.toString(), null)).thenReturn(repoRelationships);
        when(relationshipWriter.readRelationships("team", teamId.toString(), null)).thenReturn(teamRelationships);
        when(repositoryRepository.findById(repoId)).thenReturn(Optional.empty());
        when(teamRepository.findById(teamId)).thenReturn(Optional.empty());
        when(userRepository.findById(subjectUserId)).thenReturn(Optional.empty());
        when(userRepository.findById(otherUserId)).thenReturn(Optional.empty());

        RelationshipGraphResponse connectedGraph = relationshipGraphService.buildGraph(
                "repository",
                repoId.toString(),
                "user",
                subjectUserId.toString());

        RelationshipGraphResponse disconnectedGraph = relationshipGraphService.buildGraph(
                "repository",
                repoId.toString(),
                "user",
                otherUserId.toString());

        assertTrue(findEdge(connectedGraph, "user:" + subjectUserId, "team:" + teamId, "member").isHighlighted());
        assertTrue(findEdge(connectedGraph, "team:" + teamId, "repository:" + repoId, "read (effective_member)").isHighlighted());

        assertFalse(findEdge(disconnectedGraph, "user:" + subjectUserId, "team:" + teamId, "member").isHighlighted());
        assertFalse(findEdge(disconnectedGraph, "team:" + teamId, "repository:" + repoId, "read (effective_member)").isHighlighted());
    }

    @Test
    @DisplayName("Graph labels resolve to human readable names for known entity types")
    void labelsResolveToHumanReadableNames() {
        UUID repoId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        UUID prId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();

        Organization org = Organization.builder()
                .id(orgId)
                .name("acme")
                .displayName("Acme Inc")
                .build();
        Repository repository = Repository.builder()
                .id(repoId)
                .name("demo")
                .organization(org)
                .build();
        User user = User.builder()
                .id(userId)
                .username("alice")
                .displayName("Alice Doe")
                .build();
        Team team = Team.builder()
                .id(teamId)
                .name("core")
                .organization(org)
                .build();
        PullRequest pr = PullRequest.builder()
                .id(prId)
                .prNumber(42)
                .repository(repository)
                .build();
        BranchProtectionRule branchRule = BranchProtectionRule.builder()
                .id(branchId)
                .branchPattern("main")
                .repository(repository)
                .build();

        when(repositoryRepository.findById(repoId)).thenReturn(Optional.of(repository));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(teamRepository.findById(teamId)).thenReturn(Optional.of(team));
        when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
        when(pullRequestRepository.findById(prId)).thenReturn(Optional.of(pr));
        when(branchProtectionRuleRepository.findById(branchId)).thenReturn(Optional.of(branchRule));

        when(relationshipWriter.readRelationships(anyString(), anyString(), eq(null))).thenReturn(List.of());
        when(relationshipWriter.readRelationships("repository", repoId.toString(), null)).thenReturn(List.of(
                relationship("repository", repoId, "read", "user", userId, null),
                relationship("repository", repoId, "write", "team", teamId, "effective_member"),
                relationship("repository", repoId, "organization", "organization", orgId, null),
                relationship("repository", repoId, "repository", "pull_request", prId, null),
                relationship("repository", repoId, "guarded_by", "branch", branchId, null),
                SpiceDBRelationship.builder()
                        .resourceType("repository")
                        .resourceId(repoId.toString())
                        .relation("mystery")
                        .subjectType("mystery")
                        .subjectId("abc123")
                        .build()
        ));

        RelationshipGraphResponse graph = relationshipGraphService.buildGraph(
                "repository", repoId.toString(), "user", userId.toString());

        assertEquals("acme/demo · " + repoId.toString().substring(0, 8),
                findNode(graph, "repository:" + repoId).getLabel());
        assertEquals("Alice Doe (@alice) · " + userId.toString().substring(0, 8),
                findNode(graph, "user:" + userId).getLabel());
        assertEquals("core · " + teamId.toString().substring(0, 8),
                findNode(graph, "team:" + teamId).getLabel());
        assertEquals("Acme Inc · " + orgId.toString().substring(0, 8),
                findNode(graph, "organization:" + orgId).getLabel());
        assertEquals("acme/demo#42 · " + prId.toString().substring(0, 8),
                findNode(graph, "pull_request:" + prId).getLabel());
        assertEquals("main (acme/demo) · " + branchId.toString().substring(0, 8),
                findNode(graph, "branch:" + branchId).getLabel());
        assertEquals("mystery/abc123", findNode(graph, "mystery:abc123").getLabel());
    }

    @Test
    @DisplayName("Missing entities safely fall back to type/id labels")
    void missingEntitiesFallbackToTypeAndId() {
        UUID repoId = UUID.randomUUID();
        UUID missingUserId = UUID.randomUUID();

        when(relationshipWriter.readRelationships("repository", repoId.toString(), null)).thenReturn(List.of(
                relationship("repository", repoId, "read", "user", missingUserId, null)
        ));
        when(repositoryRepository.findById(repoId)).thenReturn(Optional.empty());
        when(userRepository.findById(missingUserId)).thenReturn(Optional.empty());

        RelationshipGraphResponse graph = relationshipGraphService.buildGraph(
                "repository", repoId.toString(), "user", missingUserId.toString());

        assertEquals("repository/" + repoId, findNode(graph, "repository:" + repoId).getLabel());
        assertEquals("user/" + missingUserId, findNode(graph, "user:" + missingUserId).getLabel());
    }

    private SpiceDBRelationship relationship(
            String resourceType,
            UUID resourceId,
            String relation,
            String subjectType,
            UUID subjectId,
            String subjectRelation) {
        return SpiceDBRelationship.builder()
                .resourceType(resourceType)
                .resourceId(resourceId.toString())
                .relation(relation)
                .subjectType(subjectType)
                .subjectId(subjectId.toString())
                .subjectRelation(subjectRelation)
                .build();
    }

    private RelationshipGraphResponse.GraphNode findNode(RelationshipGraphResponse graph, String nodeId) {
        return graph.getNodes().stream()
                .filter(node -> node.getId().equals(nodeId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Node not found: " + nodeId));
    }

    private RelationshipGraphResponse.GraphEdge findEdge(
            RelationshipGraphResponse graph,
        String source,
        String target,
        String relation) {
        RelationshipGraphResponse.GraphEdge edge = graph.getEdges().stream()
                .filter(candidate -> candidate.getSource().equals(source))
                .filter(candidate -> candidate.getTarget().equals(target))
                .filter(candidate -> candidate.getRelation().equals(relation))
                .findFirst()
                .orElse(null);
        assertNotNull(edge, "Edge not found: " + source + " -> " + target + " [" + relation + "]");
        return edge;
    }
}
