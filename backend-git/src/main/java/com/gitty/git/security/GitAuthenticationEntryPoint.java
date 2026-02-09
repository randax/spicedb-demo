package com.gitty.git.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class GitAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(GitAuthenticationEntryPoint.class);

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        log.debug("Authentication required for git request: {} {}", request.getMethod(), request.getRequestURI());

        response.setHeader("WWW-Authenticate", "Basic realm=\"Gitty Git Access\"");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("text/plain");
        response.getWriter().write(
                "Authentication failed. Use your Gitty Personal Access Token as the password.\n" +
                "Username can be any value (e.g., your Gitty username).\n" +
                "Generate a token at: http://localhost:3000/settings/tokens\n");
    }
}
