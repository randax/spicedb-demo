package com.gitty.api.controller;

import com.authzed.api.v1.SchemaServiceGrpc;
import com.gitty.api.dto.debug.RelationshipGraphResponse;
import com.gitty.api.entity.User;
import com.gitty.api.security.UserPrincipal;
import com.gitty.api.service.RelationshipGraphService;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DebugControllerTest {

    @Mock
    private SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub;

    @Mock
    private RelationshipGraphService relationshipGraphService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("getRelationshipGraph defaults subject to current user when no query params are provided")
    void getRelationshipGraphDefaultsSubjectFromCurrentUser() {
        User user = createUser("alice");
        setAuthenticatedUser(user);

        DebugController controller = new DebugController(schemaStub, relationshipGraphService);
        RelationshipGraphResponse graph = RelationshipGraphResponse.builder()
                .nodes(List.of())
                .edges(List.of())
                .build();
        when(relationshipGraphService.buildGraph(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(graph);

        ResponseEntity<RelationshipGraphResponse> response = controller.getRelationshipGraph(
                "repository",
                "repo-1",
                null,
                null
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(graph, response.getBody());
        verify(relationshipGraphService).buildGraph("repository", "repo-1", "user", user.getId().toString());
    }

    @Test
    @DisplayName("getRelationshipGraph uses explicit subject query params when provided")
    void getRelationshipGraphUsesExplicitSubject() {
        User user = createUser("alice");
        setAuthenticatedUser(user);

        DebugController controller = new DebugController(schemaStub, relationshipGraphService);
        RelationshipGraphResponse graph = RelationshipGraphResponse.builder()
                .nodes(List.of())
                .edges(List.of())
                .build();
        when(relationshipGraphService.buildGraph(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(graph);

        ResponseEntity<RelationshipGraphResponse> response = controller.getRelationshipGraph(
                "repository",
                "repo-1",
                "team",
                "team-123"
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(graph, response.getBody());
        verify(relationshipGraphService).buildGraph("repository", "repo-1", "team", "team-123");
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
