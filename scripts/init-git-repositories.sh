#!/bin/sh
# =============================================
# Initialize Git Repositories for Gitty Demo
# =============================================
# Creates bare git repositories with realistic
# commit history, branches, and CODEOWNERS files.
# =============================================

set -eu

REPO_BASE="${GIT_REPO_PATH:-/var/gitty/repos}"
SEED_FLAG="${REPO_BASE}/.git_repos_initialized"

# Skip if already initialized
if [ -f "$SEED_FLAG" ]; then
    echo "[init-git] Repositories already initialized. Skipping."
    exit 0
fi

# Configure git defaults
git config --global user.email "system@gitty.dev"
git config --global user.name "Gitty System"
git config --global init.defaultBranch main

# Helper: create a commit with specific author and date
make_commit() {
    local message="$1"
    local author_name="$2"
    local author_email="$3"
    local days_ago="$4"
    local date
    local now_epoch
    now_epoch=$(date +%s)
    date=$(date -d "@$((now_epoch - days_ago * 86400))" '+%Y-%m-%dT12:00:00')

    GIT_AUTHOR_NAME="$author_name" \
    GIT_AUTHOR_EMAIL="$author_email" \
    GIT_AUTHOR_DATE="$date" \
    GIT_COMMITTER_NAME="$author_name" \
    GIT_COMMITTER_EMAIL="$author_email" \
    GIT_COMMITTER_DATE="$date" \
    git commit -m "$message"
}

# =============================================
# Acme Corp: backend-api
# =============================================
init_acme_backend_api() {
    local org="acme"
    local repo="backend-api"
    local bare_path="${REPO_BASE}/${org}/${repo}.git"
    local work_dir="/tmp/gitty-init-${org}-${repo}"

    echo "[init-git] Initializing ${org}/${repo}..."

    mkdir -p "$(dirname "$bare_path")"
    git init --bare "$bare_path"
    mkdir -p "$work_dir" && cd "$work_dir"
    git init
    git remote add origin "$bare_path"

    # Commit 1: Initial commit
    cat > README.md << 'EOF'
# Backend API

Core backend API service for Acme Corp with authentication and authorization.

## Tech Stack
- Java 21 / Spring Boot 3.x
- PostgreSQL
- SpiceDB for authorization

## Getting Started
```bash
./mvnw spring-boot:run
```
EOF
    git add README.md
    make_commit "Initial commit" "Alice Anderson" "alice@acme.com" 75

    # Commit 2: Add project structure
    mkdir -p src/main/java/com/acme/api src/main/resources src/test/java/com/acme/api
    cat > src/main/java/com/acme/api/Application.java << 'JAVA'
package com.acme.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
JAVA
    cat > src/main/resources/application.yml << 'YAML'
spring:
  application:
    name: backend-api
  datasource:
    url: jdbc:postgresql://localhost:5432/acme
    username: acme
    password: ${DB_PASSWORD}
server:
  port: 8080
YAML
    git add -A
    make_commit "Add project structure and Spring Boot application" "Alice Anderson" "alice@acme.com" 70

    # Commit 3: Add authentication module
    mkdir -p src/main/java/com/acme/api/auth
    cat > src/main/java/com/acme/api/auth/AuthService.java << 'JAVA'
package com.acme.api.auth;

import org.springframework.stereotype.Service;

@Service
public class AuthService {
    public boolean validateToken(String token) {
        // JWT validation logic
        return token != null && !token.isEmpty();
    }

    public String extractUserId(String token) {
        // Extract user ID from JWT claims
        return "user-id";
    }
}
JAVA
    cat > src/main/java/com/acme/api/auth/AuthFilter.java << 'JAVA'
package com.acme.api.auth;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import java.io.IOException;

@Component
public class AuthFilter implements Filter {
    private final AuthService authService;

    public AuthFilter(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String authHeader = httpRequest.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            authService.validateToken(token);
        }
        chain.doFilter(request, response);
    }
}
JAVA
    git add -A
    make_commit "Add authentication module" "Alice Anderson" "alice@acme.com" 65

    # Commit 4: Add user service
    mkdir -p src/main/java/com/acme/api/user
    cat > src/main/java/com/acme/api/user/UserService.java << 'JAVA'
package com.acme.api.user;

import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class UserService {
    public Optional<UserDto> findByUsername(String username) {
        // Database lookup logic
        return Optional.empty();
    }

    public UserDto createUser(String username, String email) {
        return new UserDto(username, email);
    }
}
JAVA
    cat > src/main/java/com/acme/api/user/UserDto.java << 'JAVA'
package com.acme.api.user;

public record UserDto(String username, String email) {}
JAVA
    git add -A
    make_commit "Implement user service" "Bob Builder" "bob@acme.com" 58

    # Commit 5: Add tests
    mkdir -p src/test/java/com/acme/api/auth
    cat > src/test/java/com/acme/api/auth/AuthServiceTest.java << 'JAVA'
package com.acme.api.auth;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {
    private final AuthService authService = new AuthService();

    @Test
    void validateToken_withValidToken_returnsTrue() {
        assertTrue(authService.validateToken("valid-token"));
    }

    @Test
    void validateToken_withNullToken_returnsFalse() {
        assertFalse(authService.validateToken(null));
    }

    @Test
    void validateToken_withEmptyToken_returnsFalse() {
        assertFalse(authService.validateToken(""));
    }
}
JAVA
    git add -A
    make_commit "Add unit tests for auth service" "Bob Builder" "bob@acme.com" 52

    # Commit 6: Add CODEOWNERS
    cat > CODEOWNERS << 'EOF'
# Default owners
* @acme/engineering

# Security-sensitive files
/src/main/java/com/acme/api/auth/* @acme/security
/src/main/java/com/acme/api/security/* @acme/security

# Documentation
/docs/* @alice

# Infrastructure
/docker/* @acme/devops
/.github/* @acme/devops
EOF
    git add CODEOWNERS
    make_commit "Add CODEOWNERS file" "Alice Anderson" "alice@acme.com" 48

    # Commit 7: Update documentation
    mkdir -p docs
    cat > docs/API.md << 'EOF'
# API Documentation

## Authentication
All API endpoints require a valid JWT token in the Authorization header.

## Endpoints

### GET /api/users
Returns a list of users.

### GET /api/users/{id}
Returns a specific user by ID.

### POST /api/users
Creates a new user.
EOF
    git add docs/
    make_commit "Update documentation" "Charlie Chen" "charlie@acme.com" 40

    # Commit 8: Security fix
    cat > src/main/java/com/acme/api/auth/TokenValidator.java << 'JAVA'
package com.acme.api.auth;

import java.time.Instant;

public class TokenValidator {
    public boolean isTokenExpired(Instant expiry) {
        return Instant.now().isAfter(expiry);
    }

    public boolean isTokenRevoked(String tokenId) {
        // Check revocation list
        return false;
    }
}
JAVA
    git add -A
    make_commit "Fix security vulnerability in token validation" "Diana Davis" "diana@acme.com" 30

    # Commit 9: Refactor database layer
    mkdir -p src/main/java/com/acme/api/db
    cat > src/main/java/com/acme/api/db/DatabaseConfig.java << 'JAVA'
package com.acme.api.db;

import org.springframework.context.annotation.Configuration;

@Configuration
public class DatabaseConfig {
    // HikariCP connection pool configuration
}
JAVA
    git add -A
    make_commit "Refactor database layer" "Bob Builder" "bob@acme.com" 20

    # Commit 10: Add rate limiting
    mkdir -p src/main/java/com/acme/api/ratelimit
    cat > src/main/java/com/acme/api/ratelimit/RateLimiter.java << 'JAVA'
package com.acme.api.ratelimit;

import org.springframework.stereotype.Component;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimiter {
    private final ConcurrentHashMap<String, Integer> requestCounts = new ConcurrentHashMap<>();

    public boolean isAllowed(String userId) {
        int count = requestCounts.getOrDefault(userId, 0);
        if (count >= 100) {
            return false;
        }
        requestCounts.put(userId, count + 1);
        return true;
    }
}
JAVA
    git add -A
    make_commit "Add API rate limiting" "Bob Builder" "bob@acme.com" 10

    # Push to bare repo
    git push origin main

    # Create develop branch
    git checkout -b develop
    cat > src/main/java/com/acme/api/user/UserController.java << 'JAVA'
package com.acme.api.user;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{username}")
    public UserDto getUser(@PathVariable String username) {
        return userService.findByUsername(username).orElse(null);
    }
}
JAVA
    git add -A
    make_commit "Add user controller endpoint" "Charlie Chen" "charlie@acme.com" 5
    git push origin develop

    # Create feature branch
    git checkout -b feature/new-endpoint
    mkdir -p src/main/java/com/acme/api/repo
    cat > src/main/java/com/acme/api/repo/RepoController.java << 'JAVA'
package com.acme.api.repo;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/repos")
public class RepoController {
    @GetMapping
    public String listRepos() {
        return "[]";
    }
}
JAVA
    git add -A
    make_commit "WIP: Add repository listing endpoint" "Charlie Chen" "charlie@acme.com" 2
    git push origin feature/new-endpoint

    cd /
    rm -rf "$work_dir"
    echo "[init-git] ${org}/${repo} initialized successfully."
}

# =============================================
# Acme Corp: frontend-app
# =============================================
init_acme_frontend_app() {
    local org="acme"
    local repo="frontend-app"
    local bare_path="${REPO_BASE}/${org}/${repo}.git"
    local work_dir="/tmp/gitty-init-${org}-${repo}"

    echo "[init-git] Initializing ${org}/${repo}..."

    mkdir -p "$(dirname "$bare_path")"
    git init --bare "$bare_path"
    mkdir -p "$work_dir" && cd "$work_dir"
    git init
    git remote add origin "$bare_path"

    cat > README.md << 'EOF'
# Frontend App

React-based frontend application for Acme Corp.

## Tech Stack
- React 18 / Next.js 14
- TypeScript
- Tailwind CSS

## Getting Started
```bash
npm install && npm run dev
```
EOF
    git add README.md
    make_commit "Initial commit" "Charlie Chen" "charlie@acme.com" 73

    mkdir -p src/components src/pages src/styles
    cat > src/pages/index.tsx << 'TSX'
export default function Home() {
  return <div>Welcome to Acme Frontend</div>;
}
TSX
    cat > src/components/Header.tsx << 'TSX'
export function Header() {
  return <header><h1>Acme Corp</h1></header>;
}
TSX
    cat > src/styles/globals.css << 'CSS'
@tailwind base;
@tailwind components;
@tailwind utilities;
CSS
    cat > package.json << 'JSON'
{
  "name": "acme-frontend",
  "version": "1.0.0",
  "scripts": {
    "dev": "next dev",
    "build": "next build"
  }
}
JSON
    git add -A
    make_commit "Add project structure with Next.js setup" "Charlie Chen" "charlie@acme.com" 68

    cat > src/components/DarkModeToggle.tsx << 'TSX'
import { useState, useEffect } from 'react';

export function DarkModeToggle() {
  const [dark, setDark] = useState(false);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', dark);
  }, [dark]);

  return (
    <button onClick={() => setDark(!dark)}>
      {dark ? 'Light Mode' : 'Dark Mode'}
    </button>
  );
}
TSX
    git add -A
    make_commit "Implement dark mode toggle" "Charlie Chen" "charlie@acme.com" 45

    cat > src/components/RepoList.tsx << 'TSX'
interface Repo {
  name: string;
  description: string;
  visibility: 'public' | 'private';
}

export function RepoList({ repos }: { repos: Repo[] }) {
  return (
    <ul>
      {repos.map(repo => (
        <li key={repo.name}>
          <strong>{repo.name}</strong> - {repo.description}
          <span>{repo.visibility}</span>
        </li>
      ))}
    </ul>
  );
}
TSX
    git add -A
    make_commit "Add repository list component" "Charlie Chen" "charlie@acme.com" 35

    git push origin main

    cd /
    rm -rf "$work_dir"
    echo "[init-git] ${org}/${repo} initialized successfully."
}

# =============================================
# Acme Corp: docs
# =============================================
init_acme_docs() {
    local org="acme"
    local repo="docs"
    local bare_path="${REPO_BASE}/${org}/${repo}.git"
    local work_dir="/tmp/gitty-init-${org}-${repo}"

    echo "[init-git] Initializing ${org}/${repo}..."

    mkdir -p "$(dirname "$bare_path")"
    git init --bare "$bare_path"
    mkdir -p "$work_dir" && cd "$work_dir"
    git init
    git remote add origin "$bare_path"

    cat > README.md << 'EOF'
# Acme Corp Documentation

Public documentation and API reference for Acme Corp products.

## Contents
- [Getting Started](getting-started.md)
- [API Reference](api-reference.md)
- [Architecture](architecture.md)
EOF
    git add README.md
    make_commit "Initial commit" "Alice Anderson" "alice@acme.com" 70

    cat > getting-started.md << 'EOF'
# Getting Started

Welcome to Acme Corp! This guide will help you set up your development environment.

## Prerequisites
- Java 21+
- Node.js 20+
- Docker

## Quick Setup
1. Clone the repository
2. Run `docker-compose up`
3. Access the application at http://localhost:3000
EOF
    cat > api-reference.md << 'EOF'
# API Reference

## Authentication
All API requests require a Bearer token.

## Endpoints

### Organizations
- `GET /api/orgs` - List organizations
- `POST /api/orgs` - Create organization

### Repositories
- `GET /api/repos` - List repositories
- `POST /api/repos` - Create repository
- `GET /api/repos/{org}/{name}` - Get repository details
EOF
    cat > architecture.md << 'EOF'
# Architecture

## Overview
Acme Corp uses a microservices architecture with SpiceDB for authorization.

## Services
- **Backend API**: Handles web application requests
- **Git Server**: Manages git operations
- **Frontend**: User interface

## Authorization
All access control is managed through SpiceDB, enabling:
- Hierarchical team permissions
- Repository-level access control
- Branch protection enforcement
EOF
    git add -A
    make_commit "Add documentation structure" "Alice Anderson" "alice@acme.com" 62

    git push origin main

    cd /
    rm -rf "$work_dir"
    echo "[init-git] ${org}/${repo} initialized successfully."
}

# =============================================
# TechStart: mobile-app
# =============================================
init_techstart_mobile_app() {
    local org="techstart"
    local repo="mobile-app"
    local bare_path="${REPO_BASE}/${org}/${repo}.git"
    local work_dir="/tmp/gitty-init-${org}-${repo}"

    echo "[init-git] Initializing ${org}/${repo}..."

    mkdir -p "$(dirname "$bare_path")"
    git init --bare "$bare_path"
    mkdir -p "$work_dir" && cd "$work_dir"
    git init
    git remote add origin "$bare_path"

    cat > README.md << 'EOF'
# Mobile App

Cross-platform mobile payment application built with React Native.

## Tech Stack
- React Native
- TypeScript
- Expo

## Getting Started
```bash
npx expo start
```
EOF
    git add README.md
    make_commit "Initial commit" "Eve Evans" "eve@techstart.io" 60

    mkdir -p src/screens src/components src/services/auth src/services/payment
    cat > CODEOWNERS << 'EOF'
# Default owners
* @techstart/engineering

# Security-sensitive files
/src/services/payment/* @techstart/product
/src/services/auth/* @techstart/product

# Mobile-specific
/ios/* @techstart/mobile
/android/* @techstart/mobile
EOF
    cat > src/screens/HomeScreen.tsx << 'TSX'
import React from 'react';
import { View, Text } from 'react-native';

export function HomeScreen() {
  return (
    <View>
      <Text>TechStart Payments</Text>
    </View>
  );
}
TSX
    cat > src/services/auth/BiometricAuth.ts << 'TS'
export class BiometricAuth {
  static async authenticate(): Promise<boolean> {
    // Biometric authentication logic
    return true;
  }

  static async isAvailable(): Promise<boolean> {
    return true;
  }
}
TS
    cat > package.json << 'JSON'
{
  "name": "techstart-mobile",
  "version": "1.0.0",
  "scripts": {
    "start": "expo start",
    "ios": "expo run:ios",
    "android": "expo run:android"
  }
}
JSON
    git add -A
    make_commit "Add project structure and CODEOWNERS" "Eve Evans" "eve@techstart.io" 55

    cat > src/services/payment/PaymentService.ts << 'TS'
export class PaymentService {
  static async processPayment(amount: number, currency: string): Promise<boolean> {
    // Payment processing logic
    return true;
  }
}
TS
    git add -A
    make_commit "Add payment service" "Frank Foster" "frank@techstart.io" 40

    cat > src/components/PaymentForm.tsx << 'TSX'
import React, { useState } from 'react';
import { View, TextInput, Button } from 'react-native';

export function PaymentForm() {
  const [amount, setAmount] = useState('');

  return (
    <View>
      <TextInput value={amount} onChangeText={setAmount} placeholder="Amount" />
      <Button title="Pay" onPress={() => {}} />
    </View>
  );
}
TSX
    git add -A
    make_commit "Add payment form component" "Frank Foster" "frank@techstart.io" 25

    git push origin main

    # Create develop branch
    git checkout -b develop
    make_commit "Start work on push notifications" "Frank Foster" "frank@techstart.io" 3 || true
    # Need a change for commit
    echo "# Push Notifications - Coming Soon" > src/services/notifications.md
    git add -A
    make_commit "Start work on push notifications" "Frank Foster" "frank@techstart.io" 3
    git push origin develop

    cd /
    rm -rf "$work_dir"
    echo "[init-git] ${org}/${repo} initialized successfully."
}

# =============================================
# TechStart: api-gateway
# =============================================
init_techstart_api_gateway() {
    local org="techstart"
    local repo="api-gateway"
    local bare_path="${REPO_BASE}/${org}/${repo}.git"
    local work_dir="/tmp/gitty-init-${org}-${repo}"

    echo "[init-git] Initializing ${org}/${repo}..."

    mkdir -p "$(dirname "$bare_path")"
    git init --bare "$bare_path"
    mkdir -p "$work_dir" && cd "$work_dir"
    git init
    git remote add origin "$bare_path"

    cat > README.md << 'EOF'
# API Gateway

API gateway and routing service for TechStart platform.

## Tech Stack
- Go 1.22
- Chi Router
- gRPC

## Getting Started
```bash
go run cmd/gateway/main.go
```
EOF
    mkdir -p cmd/gateway internal/routing
    cat > cmd/gateway/main.go << 'GO'
package main

import (
	"fmt"
	"net/http"
)

func main() {
	http.HandleFunc("/health", func(w http.ResponseWriter, r *http.Request) {
		fmt.Fprintf(w, "OK")
	})
	http.ListenAndServe(":8080", nil)
}
GO
    cat > internal/routing/router.go << 'GO'
package routing

type Route struct {
	Path    string
	Backend string
}

func NewRouter() []Route {
	return []Route{
		{Path: "/api/payments", Backend: "payment-service:8080"},
		{Path: "/api/users", Backend: "user-service:8080"},
	}
}
GO
    git add -A
    make_commit "Initial commit with gateway structure" "Frank Foster" "frank@techstart.io" 55

    git push origin main

    cd /
    rm -rf "$work_dir"
    echo "[init-git] ${org}/${repo} initialized successfully."
}

# =============================================
# OpenSource Foundation: community-tools
# =============================================
init_opensource_community_tools() {
    local org="opensource"
    local repo="community-tools"
    local bare_path="${REPO_BASE}/${org}/${repo}.git"
    local work_dir="/tmp/gitty-init-${org}-${repo}"

    echo "[init-git] Initializing ${org}/${repo}..."

    mkdir -p "$(dirname "$bare_path")"
    git init --bare "$bare_path"
    mkdir -p "$work_dir" && cd "$work_dir"
    git init
    git remote add origin "$bare_path"

    cat > README.md << 'EOF'
# Community Tools

Open source developer tools and utilities maintained by the OpenSource Foundation.

## Tools
- **scaffold** - Project scaffolding CLI
- **lint-config** - Shared linting configuration
- **ci-templates** - CI/CD pipeline templates

## Contributing
See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines.

## License
MIT
EOF
    cat > CONTRIBUTING.md << 'EOF'
# Contributing

We welcome contributions from everyone!

## How to Contribute
1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Submit a pull request

## Code of Conduct
Be respectful and constructive in all interactions.
EOF
    cat > LICENSE << 'EOF'
MIT License

Copyright (c) 2024 OpenSource Foundation

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software.
EOF
    git add -A
    make_commit "Initial commit" "Grace Green" "grace@opensource.org" 50

    mkdir -p scaffold/templates lint-config ci-templates
    cat > scaffold/main.py << 'PYTHON'
#!/usr/bin/env python3
"""Project scaffolding CLI tool."""

import argparse
import os

def create_project(name: str, template: str) -> None:
    """Create a new project from template."""
    os.makedirs(name, exist_ok=True)
    print(f"Created project '{name}' from template '{template}'")

def main():
    parser = argparse.ArgumentParser(description='Scaffold a new project')
    parser.add_argument('name', help='Project name')
    parser.add_argument('--template', default='basic', help='Template to use')
    args = parser.parse_args()
    create_project(args.name, args.template)

if __name__ == '__main__':
    main()
PYTHON
    cat > lint-config/.eslintrc.json << 'JSON'
{
  "extends": ["eslint:recommended"],
  "rules": {
    "no-unused-vars": "warn",
    "no-console": "warn"
  }
}
JSON
    git add -A
    make_commit "Add scaffold CLI and lint configuration" "Grace Green" "grace@opensource.org" 40

    cat > ci-templates/github-actions.yml << 'YAML'
name: CI
on: [push, pull_request]
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Run tests
        run: make test
YAML
    git add -A
    make_commit "Add CI/CD pipeline templates" "Henry Hill" "henry@opensource.org" 30

    cat > scaffold/templates/python.json << 'JSON'
{
  "name": "Python Project",
  "files": {
    "main.py": "#!/usr/bin/env python3\n\ndef main():\n    pass\n\nif __name__ == '__main__':\n    main()",
    "requirements.txt": "",
    "README.md": "# {{project_name}}\n"
  }
}
JSON
    git add -A
    make_commit "Add Python project template" "Henry Hill" "henry@opensource.org" 15

    git push origin main

    cd /
    rm -rf "$work_dir"
    echo "[init-git] ${org}/${repo} initialized successfully."
}

# =============================================
# Run all initializations
# =============================================
echo "[init-git] Starting git repository initialization..."
echo "[init-git] Repo base path: ${REPO_BASE}"

mkdir -p "$REPO_BASE"

init_acme_backend_api
init_acme_frontend_app
init_acme_docs
init_techstart_mobile_app
init_techstart_api_gateway
init_opensource_community_tools

touch "$SEED_FLAG"
echo "[init-git] All git repositories initialized successfully!"
