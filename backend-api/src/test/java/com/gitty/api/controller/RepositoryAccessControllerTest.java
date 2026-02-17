package com.gitty.api.controller;

import com.gitty.api.dto.repository.RepositoryTeamCandidateResponse;
import com.gitty.api.entity.User;
import com.gitty.api.security.UserPrincipal;
import com.gitty.api.service.RepositoryAccessService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepositoryAccessControllerTest {

    @Mock
    private RepositoryAccessService repositoryAccessService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("listGrantableTeams returns repository team candidates from service")
    void listGrantableTeamsReturnsCandidates() {
        RepositoryAccessController controller = new RepositoryAccessController(repositoryAccessService);
        UUID repoId = UUID.randomUUID();
        User user = createUser("alice");
        setAuthenticatedUser(user);

        List<RepositoryTeamCandidateResponse> candidates = List.of(
                new RepositoryTeamCandidateResponse(UUID.randomUUID(), "engineering"),
                new RepositoryTeamCandidateResponse(UUID.randomUUID(), "security")
        );

        when(repositoryAccessService.listGrantableTeams(user, repoId)).thenReturn(candidates);

        ResponseEntity<List<RepositoryTeamCandidateResponse>> response = controller.listGrantableTeams(repoId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(candidates, response.getBody());
        verify(repositoryAccessService).listGrantableTeams(user, repoId);
    }

    private static void setAuthenticatedUser(User user) {
        UserPrincipal principal = new UserPrincipal(user);
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities()
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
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
