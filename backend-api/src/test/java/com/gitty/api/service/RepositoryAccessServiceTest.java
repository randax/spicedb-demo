package com.gitty.api.service;

import com.gitty.api.dto.repository.AccessLevel;
import com.gitty.api.dto.repository.GrantTeamAccessRequest;
import com.gitty.api.dto.repository.GrantUserAccessRequest;
import com.gitty.api.dto.repository.RepositoryTeamCandidateResponse;
import com.gitty.api.entity.Organization;
import com.gitty.api.entity.Repository;
import com.gitty.api.entity.Team;
import com.gitty.api.entity.User;
import com.gitty.api.exception.ConflictException;
import com.gitty.api.exception.ForbiddenException;
import com.gitty.api.repository.RepositoryRepository;
import com.gitty.api.repository.TeamRepository;
import com.gitty.api.repository.UserRepository;
import com.gitty.api.spicedb.model.AuthorizationDecision;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import com.gitty.api.spicedb.service.AuthorizationService;
import com.gitty.api.spicedb.service.RelationshipWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepositoryAccessServiceTest {

    @Mock
    private RepositoryRepository repositoryRepository;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthorizationService authorizationService;

    @Mock
    private RelationshipWriter relationshipWriter;

    private RepositoryAccessService repositoryAccessService;

    @BeforeEach
    void setUp() {
        repositoryAccessService = new RepositoryAccessService(
                repositoryRepository,
                teamRepository,
                userRepository,
                authorizationService,
                relationshipWriter
        );
    }

    @Test
    @DisplayName("listGrantableTeams returns same-org teams sorted by name when caller can manage repository access")
    void listGrantableTeamsReturnsSortedTeamsFromRepoOrg() {
        UUID repoId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        User actor = createUser("alice");
        Organization org = createOrganization(orgId, "acme");
        Repository repository = Repository.builder().id(repoId).organization(org).name("backend-api").build();

        Team zeta = Team.builder().id(UUID.randomUUID()).organization(org).name("Zeta").build();
        Team alpha = Team.builder().id(UUID.randomUUID()).organization(org).name("alpha").build();

        when(authorizationService.check(actor.getId().toString(), "manage_access", "repository", repoId.toString()))
                .thenReturn(allowedDecision());
        when(repositoryRepository.findById(repoId)).thenReturn(Optional.of(repository));
        when(teamRepository.findByOrganizationId(orgId)).thenReturn(List.of(zeta, alpha));

        List<RepositoryTeamCandidateResponse> result = repositoryAccessService.listGrantableTeams(actor, repoId);

        assertEquals(List.of("alpha", "Zeta"), result.stream().map(RepositoryTeamCandidateResponse::name).toList());
        verify(teamRepository).findByOrganizationId(orgId);
    }

    @Test
    @DisplayName("listGrantableTeams throws ForbiddenException when caller cannot manage repository access")
    void listGrantableTeamsThrowsWhenUnauthorized() {
        UUID repoId = UUID.randomUUID();
        User actor = createUser("alice");

        when(authorizationService.check(actor.getId().toString(), "manage_access", "repository", repoId.toString()))
                .thenReturn(deniedDecision());

        assertThrows(ForbiddenException.class, () -> repositoryAccessService.listGrantableTeams(actor, repoId));

        verifyNoInteractions(repositoryRepository);
        verifyNoInteractions(teamRepository);
    }

    @Test
    @DisplayName("grantTeamAccess throws ConflictException when team belongs to a different organization")
    void grantTeamAccessRejectsCrossOrgTeam() {
        UUID repoId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        User actor = createUser("alice");

        Organization repoOrg = createOrganization(UUID.randomUUID(), "acme");
        Organization otherOrg = createOrganization(UUID.randomUUID(), "globex");
        Repository repository = Repository.builder().id(repoId).organization(repoOrg).name("backend-api").build();
        Team otherOrgTeam = Team.builder().id(teamId).organization(otherOrg).name("infra").build();

        when(authorizationService.check(actor.getId().toString(), "manage_access", "repository", repoId.toString()))
                .thenReturn(allowedDecision());
        when(repositoryRepository.findById(repoId)).thenReturn(Optional.of(repository));
        when(teamRepository.findById(teamId)).thenReturn(Optional.of(otherOrgTeam));

        GrantTeamAccessRequest request = new GrantTeamAccessRequest(teamId, AccessLevel.WRITE);

        assertThrows(ConflictException.class, () -> repositoryAccessService.grantTeamAccess(actor, repoId, request));
        verify(relationshipWriter, never()).write(any(SpiceDBRelationship.class));
    }

    @Test
    @DisplayName("grantUserAccess allows granting access to an existing user regardless of organization membership")
    void grantUserAccessAllowsOutsideCollaborator() {
        UUID repoId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        User actor = createUser("alice");
        User outsideUser = createUser("external-user");
        outsideUser.setId(targetUserId);

        Organization repoOrg = createOrganization(UUID.randomUUID(), "acme");
        Repository repository = Repository.builder().id(repoId).organization(repoOrg).name("backend-api").build();

        when(authorizationService.check(actor.getId().toString(), "manage_access", "repository", repoId.toString()))
                .thenReturn(allowedDecision());
        when(repositoryRepository.findById(repoId)).thenReturn(Optional.of(repository));
        when(userRepository.findById(targetUserId)).thenReturn(Optional.of(outsideUser));
        when(relationshipWriter.readRelationships("repository", repoId.toString(), "user")).thenReturn(List.of());

        repositoryAccessService.grantUserAccess(actor, repoId, new GrantUserAccessRequest(targetUserId, AccessLevel.READ));

        ArgumentCaptor<SpiceDBRelationship> relationshipCaptor = ArgumentCaptor.forClass(SpiceDBRelationship.class);
        verify(relationshipWriter).write(relationshipCaptor.capture());
        SpiceDBRelationship relationship = relationshipCaptor.getValue();

        assertEquals("user", relationship.getSubjectType());
        assertEquals(targetUserId.toString(), relationship.getSubjectId());
        assertEquals("read", relationship.getRelation());
        assertEquals("repository", relationship.getResourceType());
        assertEquals(repoId.toString(), relationship.getResourceId());
        verify(repositoryRepository).findById(eq(repoId));
    }

    private static AuthorizationDecision allowedDecision() {
        return AuthorizationDecision.builder().allowed(true).build();
    }

    private static AuthorizationDecision deniedDecision() {
        return AuthorizationDecision.builder().allowed(false).reason("denied").build();
    }

    private static Organization createOrganization(UUID id, String name) {
        return Organization.builder()
                .id(id)
                .name(name)
                .displayName(name)
                .build();
    }

    private static User createUser(String username) {
        return User.builder()
                .id(UUID.randomUUID())
                .zitadelId("zitadel-" + username)
                .username(username)
                .email(username + "@gitty.local")
                .displayName(username)
                .build();
    }
}
