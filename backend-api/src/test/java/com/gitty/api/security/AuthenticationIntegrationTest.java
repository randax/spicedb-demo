package com.gitty.api.security;

import com.gitty.api.entity.User;
import com.gitty.api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AuthenticationIntegrationTest {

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
        registry.add("spring.security.oauth2.client.registration.zitadel.client-id", () -> "test-client-id");
        registry.add("spring.security.oauth2.client.registration.zitadel.client-secret", () -> "test-client-secret");
        registry.add("spring.security.oauth2.client.provider.zitadel.issuer-uri", () -> "http://localhost:9999");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Nested
    @DisplayName("Unauthenticated Access")
    class UnauthenticatedAccess {

        @Test
        @DisplayName("Health endpoint is accessible without authentication")
        void healthEndpointIsPublic() throws Exception {
            mockMvc.perform(get("/api/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"));
        }

        @Test
        @DisplayName("Auth me endpoint returns 401 when not authenticated")
        void authMeReturns401WhenNotAuthenticated() throws Exception {
            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("unauthorized"))
                    .andExpect(jsonPath("$.message").value("You are not logged in."))
                    .andExpect(jsonPath("$.hint").value("Use the OAuth2 login flow to authenticate. Redirect to /oauth2/authorization/zitadel to begin."))
                    .andExpect(jsonPath("$.timestamp").exists());
        }

        @Test
        @DisplayName("Protected endpoints return 401 for unauthenticated users")
        void protectedEndpointsRequireAuth() throws Exception {
            mockMvc.perform(get("/api/users/me"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Debug endpoints require authentication")
        void debugEndpointsRequireAuth() throws Exception {
            mockMvc.perform(get("/api/debug/spicedb/health"))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get("/api/debug/spicedb/schema"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Relationship graph endpoint returns 401 when not authenticated")
        void relationshipGraphReturns401WhenNotAuthenticated() throws Exception {
            mockMvc.perform(get("/api/debug/relationships/user/123"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("Authenticated Debug Access")
    class AuthenticatedDebugAccess {

        @BeforeEach
        void setUp() {
            User testUser = User.builder()
                    .zitadelId("test-zitadel-id")
                    .username("testuser")
                    .email("test@gitty.local")
                    .displayName("Test User")
                    .build();
            userRepository.save(testUser);
        }

        @Test
        @WithMockUser(username = "test-zitadel-id")
        @DisplayName("Authenticated users can access debug health endpoint")
        void authenticatedUserCanAccessDebugHealth() throws Exception {
            mockMvc.perform(get("/api/debug/spicedb/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").exists());
        }

        @Test
        @WithMockUser(username = "test-zitadel-id")
        @DisplayName("Authenticated users can access debug schema endpoint")
        void authenticatedUserCanAccessDebugSchema() throws Exception {
            mockMvc.perform(get("/api/debug/spicedb/schema"))
                    .andExpect(status().isOk());
        }

        @Test
        @WithMockUser(username = "test-zitadel-id")
        @DisplayName("Authenticated users can access relationship graph endpoint")
        void authenticatedUserCanAccessRelationshipGraph() throws Exception {
            mockMvc.perform(get("/api/debug/relationships/user/123"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("Session Management")
    class SessionManagement {

        @Test
        @DisplayName("Logged out endpoint returns success message")
        void loggedOutEndpointReturnsMessage() throws Exception {
            mockMvc.perform(get("/api/auth/logged-out"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("You have been successfully logged out."));
        }
    }

    @Nested
    @DisplayName("User Synchronization")
    class UserSynchronization {

        @Test
        @DisplayName("User can be created and found by zitadelId")
        void userCanBeCreatedAndFound() {
            User user = User.builder()
                    .zitadelId("zitadel-test-123")
                    .username("testuser")
                    .email("test@gitty.local")
                    .displayName("Test User")
                    .build();

            userRepository.save(user);

            var found = userRepository.findByZitadelId("zitadel-test-123");
            assert found.isPresent();
            assert found.get().getUsername().equals("testuser");

            userRepository.delete(user);
        }
    }
}
