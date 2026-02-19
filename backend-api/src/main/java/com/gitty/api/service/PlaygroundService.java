package com.gitty.api.service;

import com.authzed.api.v1.*;
import com.gitty.api.dto.playground.*;
import com.gitty.api.dto.user.UserResponse;
import com.gitty.api.entity.PlaygroundAssertion;
import com.gitty.api.entity.User;
import com.gitty.api.exception.SchemaValidationException;
import com.gitty.api.repository.*;
import com.gitty.api.spicedb.model.AuthorizationDecision;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import com.gitty.api.spicedb.service.AuthorizationService;
import com.gitty.api.spicedb.service.RelationshipWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class PlaygroundService {

    private static final Logger log = LoggerFactory.getLogger(PlaygroundService.class);
    private static final Pattern EMAIL_TOKEN_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    private final SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub;
    private final RelationshipWriter relationshipWriter;
    private final AuthorizationService authorizationService;
    private final PlaygroundAssertionRepository assertionRepository;
    private final SchemaVersionRepository schemaVersionRepository;
    private final PermissionsServiceGrpc.PermissionsServiceBlockingStub permissionsStub;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final TeamRepository teamRepository;
    private final RepositoryRepository repositoryRepository;
    private final PullRequestRepository pullRequestRepository;
    private final BranchProtectionRuleRepository branchProtectionRuleRepository;

    public PlaygroundService(
            SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub,
            RelationshipWriter relationshipWriter,
            AuthorizationService authorizationService,
            PlaygroundAssertionRepository assertionRepository,
            SchemaVersionRepository schemaVersionRepository,
            PermissionsServiceGrpc.PermissionsServiceBlockingStub permissionsStub,
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            TeamRepository teamRepository,
            RepositoryRepository repositoryRepository,
            PullRequestRepository pullRequestRepository,
            BranchProtectionRuleRepository branchProtectionRuleRepository) {
        this.schemaStub = schemaStub;
        this.relationshipWriter = relationshipWriter;
        this.authorizationService = authorizationService;
        this.assertionRepository = assertionRepository;
        this.schemaVersionRepository = schemaVersionRepository;
        this.permissionsStub = permissionsStub;
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.teamRepository = teamRepository;
        this.repositoryRepository = repositoryRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.branchProtectionRuleRepository = branchProtectionRuleRepository;
    }

    // --- Schema Management ---

    public SchemaResponse getCurrentSchema() {
        log.debug("Reading current schema from SpiceDB");
        try {
            ReadSchemaRequest request = ReadSchemaRequest.newBuilder().build();
            ReadSchemaResponse response = schemaStub.readSchema(request);

            var currentVersion = schemaVersionRepository.findByIsCurrent(true);
            String versionNumber = currentVersion.map(v -> v.getVersionNumber()).orElse("unknown");
            Instant lastModified = currentVersion.map(v -> v.getCreatedAt()).orElse(Instant.now());

            return new SchemaResponse(response.getSchemaText(), versionNumber, lastModified);
        } catch (Exception e) {
            log.error("Failed to read schema from SpiceDB: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to read schema from SpiceDB", e);
        }
    }

    public SchemaValidationResponse validateSchema(String schemaContent) {
        log.debug("Validating schema ({} bytes)", schemaContent.length());
        try {
            List<ValidationError> errors = new ArrayList<>();
            List<String> warnings = new ArrayList<>();

            // Basic syntax checks
            if (schemaContent.isBlank()) {
                errors.add(new ValidationError(1, 1, "Schema content cannot be empty"));
                return new SchemaValidationResponse(false, errors, warnings);
            }

            // Check for balanced braces
            int braceCount = 0;
            String[] lines = schemaContent.split("\n");
            for (int i = 0; i < lines.length; i++) {
                for (char c : lines[i].toCharArray()) {
                    if (c == '{') braceCount++;
                    if (c == '}') braceCount--;
                }
                if (braceCount < 0) {
                    errors.add(new ValidationError(i + 1, 1, "Unexpected closing brace"));
                }
            }
            if (braceCount > 0) {
                errors.add(new ValidationError(lines.length, 1, "Missing closing brace(s)"));
            }

            // Check for required 'definition' keywords
            boolean hasDefinition = false;
            Set<String> definedTypes = new HashSet<>();
            Map<String, Integer> defLineMap = new HashMap<>();
            for (int i = 0; i < lines.length; i++) {
                String trimmed = lines[i].trim();
                if (trimmed.startsWith("definition ")) {
                    hasDefinition = true;
                    String typeName = trimmed.substring(11).split("\\s+")[0].replace("{", "").trim();
                    if (!typeName.isEmpty()) {
                        definedTypes.add(typeName);
                        defLineMap.put(typeName, i + 1);
                    }
                }
            }
            if (!hasDefinition) {
                errors.add(new ValidationError(1, 1, "Schema must contain at least one definition"));
            }

            // Check for valid definition syntax (basic pattern matching)
            for (int i = 0; i < lines.length; i++) {
                String trimmed = lines[i].trim();
                // Allow:
                // - definition resource {
                // - definition user {}
                // - definition user
                if (trimmed.startsWith("definition ")
                        && !trimmed.matches("definition\\s+[a-z_][a-z0-9_]*\\s*(\\{\\s*\\}|\\{)?\\s*")) {
                    errors.add(new ValidationError(i + 1, 1, "Invalid definition syntax: " + trimmed));
                }
                if (trimmed.startsWith("relation ") && !trimmed.matches("relation\\s+[a-z_][a-z0-9_]*\\s*:.*")) {
                    errors.add(new ValidationError(i + 1, 1, "Invalid relation syntax: " + trimmed));
                }
                if (trimmed.startsWith("permission ") && !trimmed.matches("permission\\s+[a-z_][a-z0-9_]*\\s*=.*")) {
                    errors.add(new ValidationError(i + 1, 1, "Invalid permission syntax: " + trimmed));
                }
            }

            // Check for undefined types in relation type hints and build relation target metadata by definition.
            Map<String, Map<String, Set<String>>> relationTargetsByDefinition = new HashMap<>();
            String currentRelationDef = null;
            int relationDefBraceDepth = 0;
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                String trimmed = line.trim();

                if (trimmed.startsWith("definition ")) {
                    currentRelationDef = trimmed.substring(11).split("\\s+")[0].replace("{", "").trim();
                    relationTargetsByDefinition.putIfAbsent(currentRelationDef, new HashMap<>());
                    relationDefBraceDepth = countChar(line, '{') - countChar(line, '}');
                    if (relationDefBraceDepth <= 0 && line.contains("}")) {
                        currentRelationDef = null;
                    }
                    continue;
                }

                if (currentRelationDef == null) {
                    continue;
                }

                if (trimmed.startsWith("relation ") && trimmed.contains(":")) {
                    String relationName = trimmed.substring(8, trimmed.indexOf(':')).trim();
                    String afterColon = trimmed.substring(trimmed.indexOf(':') + 1).trim();
                    // Parse type references: "user", "user | team#member", "user | team | organization#admin"
                    String[] typeRefs = afterColon.split("\\|");
                    Set<String> relationTargets = new HashSet<>();
                    for (String typeRef : typeRefs) {
                        String ref = typeRef.trim();
                        if (ref.isEmpty()) continue;
                        // Extract base type from refs like:
                        // - user
                        // - team#effective_member
                        // - user:*
                        String baseType = extractBaseTypeFromRelationRef(ref);
                        if (!baseType.isEmpty()) {
                            relationTargets.add(baseType);
                            if (!definedTypes.contains(baseType)) {
                                errors.add(new ValidationError(i + 1, 1,
                                        "Undefined type '" + baseType + "' referenced in relation. "
                                        + "Did you mean one of: " + definedTypes));
                            }
                        }
                    }
                    if (!relationName.isEmpty()) {
                        relationTargetsByDefinition
                                .computeIfAbsent(currentRelationDef, k -> new HashMap<>())
                                .put(relationName, relationTargets);
                    }
                }

                relationDefBraceDepth += countChar(line, '{') - countChar(line, '}');
                if (relationDefBraceDepth <= 0 && line.contains("}")) {
                    currentRelationDef = null;
                }
            }

            // Build dependency graph, validate permission expression dependencies, and check for circular dependencies
            Map<String, Set<String>> depGraph = new HashMap<>();
            String currentDef = null;
            int permissionDefBraceDepth = 0;
            Pattern arrowRefPattern = Pattern.compile("([a-z_][a-z0-9_]*)\\s*->");
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                String trimmed = line.trim();
                if (trimmed.startsWith("definition ")) {
                    currentDef = trimmed.substring(11).split("\\s+")[0].replace("{", "").trim();
                    depGraph.putIfAbsent(currentDef, new HashSet<>());
                    permissionDefBraceDepth = countChar(line, '{') - countChar(line, '}');
                    if (permissionDefBraceDepth <= 0 && line.contains("}")) {
                        currentDef = null;
                    }
                } else if (currentDef != null && trimmed.startsWith("permission ") && trimmed.contains("->")) {
                    // Extract arrow references like:
                    // - organization->view (relation name equals type name)
                    // - child->effective_member (relation name points to target type(s))
                    Matcher matcher = arrowRefPattern.matcher(trimmed);
                    while (matcher.find()) {
                        String sourceRef = matcher.group(1);
                        Set<String> targetTypes = new HashSet<>();

                        Map<String, Set<String>> relationTargets = relationTargetsByDefinition
                                .getOrDefault(currentDef, Map.of());
                        Set<String> relationResolvedTargets = relationTargets.get(sourceRef);
                        if (relationResolvedTargets != null) {
                            if (!relationResolvedTargets.isEmpty()) {
                                targetTypes.addAll(relationResolvedTargets);
                            } else {
                                // Relation exists but static parsing could not infer target types.
                                // Do not misclassify it as an undefined type token.
                                continue;
                            }
                        } else if (definedTypes.contains(sourceRef)) {
                            // Backward-compatible fallback for schemas where source token is directly a type.
                            targetTypes.add(sourceRef);
                        } else {
                            errors.add(new ValidationError(i + 1, 1,
                                    "Undefined type '" + sourceRef + "' referenced in permission expression. "
                                    + "Did you mean one of: " + definedTypes));
                            continue;
                        }

                        for (String depType : targetTypes) {
                            if (definedTypes.contains(depType)) {
                                depGraph.computeIfAbsent(currentDef, k -> new HashSet<>()).add(depType);
                            } else {
                                errors.add(new ValidationError(i + 1, 1,
                                        "Undefined type '" + depType + "' referenced in permission expression. "
                                        + "Did you mean one of: " + definedTypes));
                            }
                        }
                    }
                }

                if (currentDef != null) {
                    permissionDefBraceDepth += countChar(line, '{') - countChar(line, '}');
                    if (permissionDefBraceDepth <= 0 && line.contains("}")) {
                        currentDef = null;
                    }
                }
            }

            // Detect cycles using DFS
            Set<String> visited = new HashSet<>();
            Set<String> inStack = new HashSet<>();
            for (String type : depGraph.keySet()) {
                List<String> cyclePath = new ArrayList<>();
                if (detectCycle(type, depGraph, visited, inStack, cyclePath)) {
                    String cycleMsg = cyclePath.stream()
                            .map(t -> t + " (line " + defLineMap.getOrDefault(t, 0) + ")")
                            .collect(Collectors.joining(" -> "));
                    warnings.add("Potential circular dependency detected: " + cycleMsg);
                    break;
                }
            }

            if (errors.isEmpty()) {
                warnings.add("Static validation passed. Apply schema for full SpiceDB validation.");
            }

            return new SchemaValidationResponse(errors.isEmpty(), errors, warnings);
        } catch (Exception e) {
            log.error("Schema validation failed: {}", e.getMessage(), e);
            return new SchemaValidationResponse(false,
                    List.of(new ValidationError(null, null, "Validation error: " + e.getMessage())),
                    List.of());
        }
    }

    private String extractBaseTypeFromRelationRef(String ref) {
        String candidate = ref.trim();

        // Strip subject relation (e.g., team#effective_member -> team).
        int relationSeparator = candidate.indexOf('#');
        if (relationSeparator >= 0) {
            candidate = candidate.substring(0, relationSeparator);
        }

        // Strip wildcard/object suffix (e.g., user:* -> user).
        int objectSeparator = candidate.indexOf(':');
        if (objectSeparator >= 0) {
            candidate = candidate.substring(0, objectSeparator);
        }

        return candidate.trim();
    }

    private int countChar(String text, char target) {
        int count = 0;
        for (char ch : text.toCharArray()) {
            if (ch == target) {
                count++;
            }
        }
        return count;
    }

    private boolean detectCycle(String node, Map<String, Set<String>> graph,
                                 Set<String> visited, Set<String> inStack, List<String> path) {
        if (inStack.contains(node)) {
            path.add(node);
            return true;
        }
        if (visited.contains(node)) {
            return false;
        }
        visited.add(node);
        inStack.add(node);
        path.add(node);

        Set<String> neighbors = graph.getOrDefault(node, Set.of());
        for (String neighbor : neighbors) {
            if (detectCycle(neighbor, graph, visited, inStack, path)) {
                return true;
            }
        }

        inStack.remove(node);
        path.remove(path.size() - 1);
        return false;
    }

    public SchemaResponse applySchema(User user, String schemaContent) {
        log.info("Applying schema ({} bytes) by user {}", schemaContent.length(),
                user != null ? user.getUsername() : "system");

        // Validate before applying
        SchemaValidationResponse validation = validateSchema(schemaContent);
        if (!validation.valid()) {
            throw new SchemaValidationException(validation.errors());
        }

        try {
            WriteSchemaRequest request = WriteSchemaRequest.newBuilder()
                    .setSchema(schemaContent)
                    .build();
            schemaStub.writeSchema(request);
            log.info("Schema applied to SpiceDB successfully");

            var currentVersion = schemaVersionRepository.findByIsCurrent(true);
            String versionNumber = currentVersion.map(v -> v.getVersionNumber()).orElse("v1.0.0");

            return new SchemaResponse(schemaContent, versionNumber, Instant.now());
        } catch (io.grpc.StatusRuntimeException e) {
            String message = e.getStatus().getDescription();
            log.error("Failed to apply schema: {}", message, e);
            throw new SchemaValidationException(
                    List.of(new ValidationError(null, null, message != null ? message : e.getMessage()))
            );
        }
    }

    public List<String> getDiff(String oldSchema, String newSchema) {
        String[] oldLines = oldSchema.split("\n");
        String[] newLines = newSchema.split("\n");
        List<String> diff = new ArrayList<>();

        int maxLines = Math.max(oldLines.length, newLines.length);
        for (int i = 0; i < maxLines; i++) {
            String oldLine = i < oldLines.length ? oldLines[i] : "";
            String newLine = i < newLines.length ? newLines[i] : "";

            if (!oldLine.equals(newLine)) {
                if (i < oldLines.length) {
                    diff.add("- " + oldLine);
                }
                if (i < newLines.length) {
                    diff.add("+ " + newLine);
                }
            } else {
                diff.add("  " + oldLine);
            }
        }
        return diff;
    }

    // --- Relationship Management ---

    public PaginatedRelationshipsResponse listRelationships(String resourceType, String searchText, int page, int size) {
        log.debug("Listing relationships for type: {}, search: {}, page: {}, size: {}", resourceType, searchText, page, size);

        int start = page * size;
        int needed = start + size;
        int maxScan = Math.max(needed, 10000);
        int scanned = 0;
        boolean hasSearchFilter = searchText != null && !searchText.isBlank();
        String lowerSearch = hasSearchFilter ? searchText.toLowerCase() : null;

        List<SpiceDBRelationship> collected = new ArrayList<>(Math.min(needed, 500));
        int total = 0;

        String[] types = (resourceType != null && !resourceType.isBlank())
                ? new String[]{resourceType}
                : new String[]{"organization", "team", "repository", "pull_request", "branch"};

        boolean scanLimitReached = false;
        for (String type : types) {
            if (scanLimitReached) break;
            try {
                ReadRelationshipsRequest request = ReadRelationshipsRequest.newBuilder()
                        .setConsistency(Consistency.newBuilder().setFullyConsistent(true).build())
                        .setRelationshipFilter(RelationshipFilter.newBuilder()
                                .setResourceType(type)
                                .build())
                        .build();

                Iterator<ReadRelationshipsResponse> responseIterator = permissionsStub.readRelationships(request);
                while (responseIterator.hasNext()) {
                    ReadRelationshipsResponse response = responseIterator.next();
                    Relationship rel = response.getRelationship();

                    if (hasSearchFilter && !matchesSearch(rel, lowerSearch)) {
                        continue;
                    }

                    if (collected.size() < needed) {
                        String optionalRelation = rel.getSubject().getOptionalRelation();
                        collected.add(SpiceDBRelationship.builder()
                                .resourceType(rel.getResource().getObjectType())
                                .resourceId(rel.getResource().getObjectId())
                                .relation(rel.getRelation())
                                .subjectType(rel.getSubject().getObject().getObjectType())
                                .subjectId(rel.getSubject().getObject().getObjectId())
                                .subjectRelation(optionalRelation.isEmpty() ? null : optionalRelation)
                                .build());
                    }
                    total++;
                    scanned++;
                    if (scanned > maxScan) {
                        scanLimitReached = true;
                        break;
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to read relationships for type {}: {}", type, e.getMessage());
            }
        }

        if (scanned >= maxScan) {
            total = -1; // sentinel: too many results to count exactly
        }

        if (total != -1 && start >= total) {
            return new PaginatedRelationshipsResponse(List.of(), total, page, size);
        }

        int end = Math.min(start + size, collected.size());
        Map<String, String> labelCache = new HashMap<>();
        List<RelationshipResponse> items = collected.subList(start, end).stream()
                .map(rel -> toRelationshipResponse(rel, labelCache))
                .collect(Collectors.toList());

        return new PaginatedRelationshipsResponse(items, total, page, size);
    }

    private boolean matchesSearch(Relationship rel, String lowerSearch) {
        return rel.getResource().getObjectType().toLowerCase().contains(lowerSearch)
                || rel.getResource().getObjectId().toLowerCase().contains(lowerSearch)
                || rel.getRelation().toLowerCase().contains(lowerSearch)
                || rel.getSubject().getObject().getObjectType().toLowerCase().contains(lowerSearch)
                || rel.getSubject().getObject().getObjectId().toLowerCase().contains(lowerSearch)
                || (!rel.getSubject().getOptionalRelation().isEmpty()
                    && rel.getSubject().getOptionalRelation().toLowerCase().contains(lowerSearch));
    }

    public RelationshipResponse createRelationship(CreateRelationshipRequest request) {
        log.info("Creating relationship: {}:{}#{}@{}:{}", request.resourceType(), request.resourceId(),
                request.relation(), request.subjectType(), request.subjectId());

        String normalizedResourceId = normalizeEntityId(request.resourceType(), request.resourceId());
        String normalizedSubjectId = normalizeEntityId(request.subjectType(), request.subjectId());

        if (!Objects.equals(request.resourceId(), normalizedResourceId)
                || !Objects.equals(request.subjectId(), normalizedSubjectId)) {
            log.debug("Normalized relationship IDs: resource {}:{} -> {}:{}, subject {}:{} -> {}:{}",
                    request.resourceType(), request.resourceId(),
                    request.resourceType(), normalizedResourceId,
                    request.subjectType(), request.subjectId(),
                    request.subjectType(), normalizedSubjectId);
        }

        SpiceDBRelationship relationship = SpiceDBRelationship.builder()
                .resourceType(request.resourceType())
                .resourceId(normalizedResourceId)
                .relation(request.relation())
                .subjectType(request.subjectType())
                .subjectId(normalizedSubjectId)
                .subjectRelation(request.subjectRelation())
                .build();

        relationshipWriter.write(relationship);
        return toRelationshipResponse(relationship);
    }

    public void deleteRelationship(String relationshipId) {
        log.info("Deleting relationship: {}", relationshipId);

        SpiceDBRelationship relationship = parseRelationshipId(relationshipId);
        relationshipWriter.delete(relationship);
    }

    // --- Permission Testing ---

    public PermissionCheckResponse checkPermission(PermissionCheckRequest request) {
        log.debug("Checking permission: {} can {} {}", request.subject(), request.permission(), request.resource());

        long startTime = System.currentTimeMillis();

        // Parse subject (format: "type:id" or "type:id#relation")
        String[] subjectParts = request.subject().split(":", 2);
        if (subjectParts.length != 2) {
            return new PermissionCheckResponse(false, "Invalid subject format. Expected 'type:id' or 'type:id#relation'", List.of(), 0);
        }

        String subjectType = subjectParts[0];
        String subjectIdAndRelation = subjectParts[1];
        String subjectId;
        String subjectRelation = null;

        // Check for optional relation (e.g., "team:engineering#member")
        if (subjectIdAndRelation.contains("#")) {
            String[] idRelParts = subjectIdAndRelation.split("#", 2);
            subjectId = idRelParts[0];
            subjectRelation = idRelParts[1];
        } else {
            subjectId = subjectIdAndRelation;
        }

        // Parse resource (format: "type:id")
        String[] resourceParts = request.resource().split(":", 2);
        if (resourceParts.length != 2) {
            return new PermissionCheckResponse(false, "Invalid resource format. Expected 'type:id'", List.of(), 0);
        }

        String resourceType = resourceParts[0];
        String resourceId = resourceParts[1];

        String normalizedSubjectId = normalizeEntityId(subjectType, subjectId);
        String normalizedResourceId = normalizeEntityId(resourceType, resourceId);

        AuthorizationDecision decision = authorizationService.check(subjectType, normalizedSubjectId, subjectRelation,
                request.permission(), resourceType, normalizedResourceId);
        long duration = System.currentTimeMillis() - startTime;

        List<String> permissionPath = new ArrayList<>();
        permissionPath.add(request.subject() + " -> " + request.permission() + " -> " + request.resource());

        return new PermissionCheckResponse(
                decision.isAllowed(),
                decision.getReason(),
                permissionPath,
                duration
        );
    }

    // --- Assertion Management ---

    public List<AssertionResponse> listAssertions(User user) {
        List<PlaygroundAssertion> assertions = (user != null)
                ? assertionRepository.findByCreatedByOrderByCreatedAtDesc(user)
                : assertionRepository.findAllByOrderByCreatedAtDesc();
        return assertions.stream().map(this::toAssertionResponse).collect(Collectors.toList());
    }

    public AssertionResponse createAssertion(User user, CreateAssertionRequest request) {
        log.info("Creating assertion: {} {} can {} {}", request.assertionType(),
                request.subject(), request.permission(), request.resource());

        PlaygroundAssertion assertion = PlaygroundAssertion.builder()
                .assertionType(request.assertionType())
                .subject(request.subject())
                .permission(request.permission())
                .resource(request.resource())
                .description(request.description())
                .createdBy(user)
                .build();

        assertion = assertionRepository.save(assertion);
        return toAssertionResponse(assertion);
    }

    public void deleteAssertion(UUID assertionId) {
        assertionRepository.deleteById(assertionId);
    }

    public ValidationResultResponse runValidation(User user) {
        log.info("Running validation for user {}", user != null ? user.getUsername() : "all");

        List<PlaygroundAssertion> assertions = (user != null)
                ? assertionRepository.findByCreatedByOrderByCreatedAtDesc(user)
                : assertionRepository.findAllByOrderByCreatedAtDesc();

        List<AssertionResult> results = new ArrayList<>();
        int passed = 0;
        int failed = 0;

        for (PlaygroundAssertion assertion : assertions) {
            PermissionCheckRequest checkRequest = new PermissionCheckRequest(
                    assertion.getSubject(), assertion.getPermission(), assertion.getResource());
            PermissionCheckResponse checkResponse = checkPermission(checkRequest);

            boolean expectedResult = "assertTrue".equals(assertion.getAssertionType());
            boolean actualResult = checkResponse.allowed();
            boolean assertionPassed = expectedResult == actualResult;

            if (assertionPassed) passed++;
            else failed++;

            results.add(new AssertionResult(
                    toAssertionResponse(assertion),
                    assertionPassed,
                    actualResult,
                    expectedResult,
                    checkResponse.reason()
            ));
        }

        return new ValidationResultResponse(assertions.size(), passed, failed, results);
    }

    // --- Entity Search ---

    public List<EntityOption> searchUsers(String query) {
        if (query == null || query.isBlank()) {
            return userRepository.findAll(PageRequest.of(0, 20)).stream()
                    .map(u -> new EntityOption(u.getId().toString(), u.getUsername() + (u.getEmail() != null ? " (" + u.getEmail() + ")" : "")))
                    .collect(Collectors.toList());
        }
        return userRepository.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(query, query, PageRequest.of(0, 20)).stream()
                .map(u -> new EntityOption(u.getId().toString(), u.getUsername() + (u.getEmail() != null ? " (" + u.getEmail() + ")" : "")))
                .collect(Collectors.toList());
    }

    public List<EntityOption> searchOrganizations(String query) {
        if (query == null || query.isBlank()) {
            return organizationRepository.findAll(PageRequest.of(0, 20)).stream()
                    .map(o -> new EntityOption(o.getId().toString(), o.getDisplayName() != null ? o.getName() + " (" + o.getDisplayName() + ")" : o.getName()))
                    .collect(Collectors.toList());
        }
        return organizationRepository.findByNameContainingIgnoreCase(query, PageRequest.of(0, 20)).stream()
                .map(o -> new EntityOption(o.getId().toString(), o.getDisplayName() != null ? o.getName() + " (" + o.getDisplayName() + ")" : o.getName()))
                .collect(Collectors.toList());
    }

    public List<EntityOption> searchTeams(String query) {
        if (query == null || query.isBlank()) {
            return teamRepository.findAll(PageRequest.of(0, 20)).stream()
                    .map(t -> new EntityOption(t.getId().toString(), t.getName()))
                    .collect(Collectors.toList());
        }
        return teamRepository.findByNameContainingIgnoreCase(query, PageRequest.of(0, 20)).stream()
                .map(t -> new EntityOption(t.getId().toString(), t.getName()))
                .collect(Collectors.toList());
    }

    public List<EntityOption> searchRepositories(String query) {
        if (query == null || query.isBlank()) {
            return repositoryRepository.findAll(PageRequest.of(0, 20)).stream()
                    .map(r -> new EntityOption(r.getId().toString(), r.getName()))
                    .collect(Collectors.toList());
        }
        return repositoryRepository.findByNameContainingIgnoreCase(query, PageRequest.of(0, 20)).stream()
                .map(r -> new EntityOption(r.getId().toString(), r.getName()))
                .collect(Collectors.toList());
    }

    public List<EntityOption> searchPullRequests(String query) {
        if (query == null || query.isBlank()) {
            return pullRequestRepository.findAll(PageRequest.of(0, 20)).stream()
                    .map(pr -> new EntityOption(
                            pr.getId().toString(),
                            pr.getRepository().getName() + " #" + pr.getPrNumber() + ": " + pr.getTitle()))
                    .collect(Collectors.toList());
        }
        return pullRequestRepository.findByTitleContainingIgnoreCase(query, PageRequest.of(0, 20)).stream()
                .map(pr -> new EntityOption(
                        pr.getId().toString(),
                        pr.getRepository().getName() + " #" + pr.getPrNumber() + ": " + pr.getTitle()))
                .collect(Collectors.toList());
    }

    public List<EntityOption> searchBranches(String query) {
        if (query == null || query.isBlank()) {
            return branchProtectionRuleRepository.findAll(PageRequest.of(0, 20)).stream()
                    .map(rule -> new EntityOption(
                            rule.getId().toString(),
                            rule.getBranchPattern() + " (" + rule.getRepository().getName() + ")"))
                    .collect(Collectors.toList());
        }
        return branchProtectionRuleRepository.findByBranchPatternContainingIgnoreCase(query, PageRequest.of(0, 20)).stream()
                .map(rule -> new EntityOption(
                        rule.getId().toString(),
                        rule.getBranchPattern() + " (" + rule.getRepository().getName() + ")"))
                .collect(Collectors.toList());
    }

    // --- Schema Permission Parsing ---

    public List<String> getPermissionsForResourceType(String resourceType) {
        log.debug("Getting permissions for resource type: {}", resourceType);
        try {
            ReadSchemaRequest request = ReadSchemaRequest.newBuilder().build();
            ReadSchemaResponse response = schemaStub.readSchema(request);
            String schemaText = response.getSchemaText();

            return parsePermissionsFromSchema(schemaText, resourceType);
        } catch (Exception e) {
            log.error("Failed to get permissions for type {}: {}", resourceType, e.getMessage(), e);
            return List.of();
        }
    }

    private List<String> parsePermissionsFromSchema(String schemaText, String resourceType) {
        List<String> permissions = new ArrayList<>();
        String[] lines = schemaText.split("\n");
        boolean inTargetDefinition = false;
        int braceDepth = 0;

        for (String line : lines) {
            String trimmed = line.trim();

            if (trimmed.startsWith("definition " + resourceType)) {
                inTargetDefinition = true;
                braceDepth = 0;
                for (char c : trimmed.toCharArray()) {
                    if (c == '{') braceDepth++;
                    if (c == '}') braceDepth--;
                }
                continue;
            }

            if (inTargetDefinition) {
                for (char c : trimmed.toCharArray()) {
                    if (c == '{') braceDepth++;
                    if (c == '}') braceDepth--;
                }

                if (trimmed.startsWith("permission ")) {
                    Matcher matcher = Pattern.compile("permission\\s+([a-z_][a-z0-9_]*)").matcher(trimmed);
                    if (matcher.find()) {
                        permissions.add(matcher.group(1));
                    }
                }

                if (braceDepth <= 0) {
                    inTargetDefinition = false;
                }
            }
        }

        return permissions;
    }

    // --- Assertion Update & Run-Single ---

    public AssertionResponse updateAssertion(UUID assertionId, UpdateAssertionRequest request) {
        log.info("Updating assertion {}: {} {} can {} {}", assertionId, request.assertionType(),
                request.subject(), request.permission(), request.resource());

        PlaygroundAssertion assertion = assertionRepository.findById(assertionId)
                .orElseThrow(() -> new IllegalArgumentException("Assertion not found: " + assertionId));

        assertion.setAssertionType(request.assertionType());
        assertion.setSubject(request.subject());
        assertion.setPermission(request.permission());
        assertion.setResource(request.resource());
        assertion.setDescription(request.description());

        assertion = assertionRepository.save(assertion);
        return toAssertionResponse(assertion);
    }

    public AssertionResult runSingleAssertion(UUID assertionId) {
        log.info("Running single assertion: {}", assertionId);

        PlaygroundAssertion assertion = assertionRepository.findById(assertionId)
                .orElseThrow(() -> new IllegalArgumentException("Assertion not found: " + assertionId));

        PermissionCheckRequest checkRequest = new PermissionCheckRequest(
                assertion.getSubject(), assertion.getPermission(), assertion.getResource());
        PermissionCheckResponse checkResponse = checkPermission(checkRequest);

        boolean expectedResult = "assertTrue".equals(assertion.getAssertionType());
        boolean actualResult = checkResponse.allowed();
        boolean assertionPassed = expectedResult == actualResult;

        return new AssertionResult(
                toAssertionResponse(assertion),
                assertionPassed,
                actualResult,
                expectedResult,
                checkResponse.reason()
        );
    }

    // --- Export/Import ---

    public String exportWorkspace() {
        StringBuilder yaml = new StringBuilder();

        // Export schema
        try {
            ReadSchemaRequest request = ReadSchemaRequest.newBuilder().build();
            ReadSchemaResponse response = schemaStub.readSchema(request);
            yaml.append("schema: |\n");
            for (String line : response.getSchemaText().split("\n")) {
                yaml.append("  ").append(line).append("\n");
            }
        } catch (Exception e) {
            log.warn("Failed to export schema: {}", e.getMessage());
        }

        yaml.append("\n");

        // Export relationships
        yaml.append("relationships:\n");
        for (String type : new String[]{"organization", "team", "repository", "pull_request", "branch"}) {
            try {
                ReadRelationshipsRequest request = ReadRelationshipsRequest.newBuilder()
                        .setConsistency(Consistency.newBuilder().setFullyConsistent(true).build())
                        .setRelationshipFilter(RelationshipFilter.newBuilder()
                                .setResourceType(type)
                                .build())
                        .build();
                Iterator<ReadRelationshipsResponse> iter = permissionsStub.readRelationships(request);
                while (iter.hasNext()) {
                    Relationship rel = iter.next().getRelationship();
                    yaml.append("  - resource: ").append(rel.getResource().getObjectType())
                            .append(":").append(rel.getResource().getObjectId()).append("\n");
                    yaml.append("    relation: ").append(rel.getRelation()).append("\n");
                    String subject = rel.getSubject().getObject().getObjectType() + ":" +
                            rel.getSubject().getObject().getObjectId();
                    String optRel = rel.getSubject().getOptionalRelation();
                    if (optRel != null && !optRel.isEmpty()) {
                        subject += "#" + optRel;
                    }
                    yaml.append("    subject: ").append(subject).append("\n");
                }
            } catch (Exception e) {
                log.warn("Failed to export relationships for type {}: {}", type, e.getMessage());
            }
        }

        yaml.append("\n");

        // Export assertions
        List<PlaygroundAssertion> assertions = assertionRepository.findAllByOrderByCreatedAtDesc();
        if (!assertions.isEmpty()) {
            yaml.append("assertions:\n");
            yaml.append("  assertTrue:\n");
            for (PlaygroundAssertion a : assertions) {
                if ("assertTrue".equals(a.getAssertionType())) {
                    yaml.append("    - subject: ").append(a.getSubject()).append("\n");
                    yaml.append("      permission: ").append(a.getPermission()).append("\n");
                    yaml.append("      resource: ").append(a.getResource()).append("\n");
                    if (a.getDescription() != null) {
                        yaml.append("      description: \"").append(a.getDescription()).append("\"\n");
                    }
                }
            }
            yaml.append("  assertFalse:\n");
            for (PlaygroundAssertion a : assertions) {
                if ("assertFalse".equals(a.getAssertionType())) {
                    yaml.append("    - subject: ").append(a.getSubject()).append("\n");
                    yaml.append("      permission: ").append(a.getPermission()).append("\n");
                    yaml.append("      resource: ").append(a.getResource()).append("\n");
                    if (a.getDescription() != null) {
                        yaml.append("      description: \"").append(a.getDescription()).append("\"\n");
                    }
                }
            }
        }

        return yaml.toString();
    }

    // --- Helpers ---

    private String normalizeEntityId(String entityType, String rawId) {
        if (!hasText(rawId)) {
            return rawId;
        }

        String trimmed = rawId.trim();

        if ("user".equals(entityType) && "*".equals(trimmed)) {
            return trimmed;
        }

        if (parseUuid(trimmed).isPresent()) {
            return trimmed;
        }

        return switch (entityType) {
            case "user" -> normalizeUserId(trimmed);
            case "organization" -> normalizeOrganizationId(trimmed);
            case "team" -> normalizeTeamId(trimmed);
            case "repository" -> normalizeRepositoryId(trimmed);
            default -> trimmed;
        };
    }

    private String normalizeUserId(String rawId) {
        return lookupUserId(rawId)
                .or(() -> {
                    String stripped = stripLabelSuffix(rawId);
                    if (!stripped.equals(rawId)) {
                        return lookupUserId(stripped);
                    }
                    return Optional.empty();
                })
                .or(() -> extractEmailToken(rawId).flatMap(this::lookupUserId))
                .orElse(rawId);
    }

    private Optional<String> lookupUserId(String candidate) {
        if (!hasText(candidate)) {
            return Optional.empty();
        }

        String value = candidate.trim();

        Optional<String> direct = userRepository.findByUsername(value)
                .or(() -> userRepository.findByEmail(value))
                .map(user -> user.getId().toString());
        if (direct.isPresent()) {
            return direct;
        }

        List<User> exactIgnoreCaseMatches = userRepository
                .findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(value, value, PageRequest.of(0, 20))
                .stream()
                .filter(user -> value.equalsIgnoreCase(user.getUsername()) || value.equalsIgnoreCase(user.getEmail()))
                .toList();

        if (exactIgnoreCaseMatches.size() == 1) {
            return Optional.of(exactIgnoreCaseMatches.get(0).getId().toString());
        }

        return Optional.empty();
    }

    private String normalizeOrganizationId(String rawId) {
        return lookupOrganizationId(rawId)
                .or(() -> {
                    String stripped = stripLabelSuffix(rawId);
                    if (!stripped.equals(rawId)) {
                        return lookupOrganizationId(stripped);
                    }
                    return Optional.empty();
                })
                .orElse(rawId);
    }

    private Optional<String> lookupOrganizationId(String candidate) {
        if (!hasText(candidate)) {
            return Optional.empty();
        }

        String value = candidate.trim();

        Optional<String> direct = organizationRepository.findByName(value)
                .map(org -> org.getId().toString());
        if (direct.isPresent()) {
            return direct;
        }

        var exactMatches = organizationRepository.findByNameContainingIgnoreCase(value, PageRequest.of(0, 20))
                .stream()
                .filter(org -> value.equalsIgnoreCase(org.getName())
                        || (hasText(org.getDisplayName()) && value.equalsIgnoreCase(org.getDisplayName())))
                .toList();

        if (exactMatches.size() == 1) {
            return Optional.of(exactMatches.get(0).getId().toString());
        }

        return Optional.empty();
    }

    private String normalizeTeamId(String rawId) {
        return lookupTeamId(rawId)
                .or(() -> {
                    String stripped = stripLabelSuffix(rawId);
                    if (!stripped.equals(rawId)) {
                        return lookupTeamId(stripped);
                    }
                    return Optional.empty();
                })
                .orElse(rawId);
    }

    private Optional<String> lookupTeamId(String candidate) {
        if (!hasText(candidate)) {
            return Optional.empty();
        }

        String value = candidate.trim();

        var exactMatches = teamRepository.findByNameContainingIgnoreCase(value, PageRequest.of(0, 20))
                .stream()
                .filter(team -> value.equalsIgnoreCase(team.getName()))
                .toList();

        if (exactMatches.size() == 1) {
            return Optional.of(exactMatches.get(0).getId().toString());
        }

        return Optional.empty();
    }

    private String normalizeRepositoryId(String rawId) {
        return lookupRepositoryId(rawId)
                .or(() -> {
                    String stripped = stripLabelSuffix(rawId);
                    if (!stripped.equals(rawId)) {
                        return lookupRepositoryId(stripped);
                    }
                    return Optional.empty();
                })
                .orElse(rawId);
    }

    private Optional<String> lookupRepositoryId(String candidate) {
        if (!hasText(candidate)) {
            return Optional.empty();
        }

        String value = candidate.trim();

        var exactMatches = repositoryRepository.findByNameContainingIgnoreCase(value, PageRequest.of(0, 20))
                .stream()
                .filter(repo -> value.equalsIgnoreCase(repo.getName()))
                .toList();

        if (exactMatches.size() == 1) {
            return Optional.of(exactMatches.get(0).getId().toString());
        }

        return Optional.empty();
    }

    private Optional<String> extractEmailToken(String value) {
        Matcher matcher = EMAIL_TOKEN_PATTERN.matcher(value);
        if (matcher.find()) {
            return Optional.of(matcher.group());
        }
        return Optional.empty();
    }

    private String stripLabelSuffix(String value) {
        int labelSeparator = value.indexOf(" (");
        if (labelSeparator > 0 && value.endsWith(")")) {
            return value.substring(0, labelSeparator).trim();
        }
        return value;
    }

    private RelationshipResponse toRelationshipResponse(SpiceDBRelationship rel) {
        return toRelationshipResponse(rel, new HashMap<>());
    }

    private RelationshipResponse toRelationshipResponse(SpiceDBRelationship rel, Map<String, String> labelCache) {
        String id = rel.getResourceType() + ":" + rel.getResourceId() + "#" +
                rel.getRelation() + "@" + rel.getSubjectType() + ":" + rel.getSubjectId();
        if (rel.getSubjectRelation() != null) {
            id += "#" + rel.getSubjectRelation();
        }

        String resourceLabel = resolveEntityLabel(rel.getResourceType(), rel.getResourceId(), labelCache);
        String subjectLabel = resolveEntityLabel(rel.getSubjectType(), rel.getSubjectId(), labelCache);

        return new RelationshipResponse(
                id,
                rel.getResourceType(),
                rel.getResourceId(),
                resourceLabel,
                rel.getRelation(),
                rel.getSubjectType(),
                rel.getSubjectId(),
                subjectLabel,
                rel.getSubjectRelation()
        );
    }

    private String resolveEntityLabel(String type, String id, Map<String, String> labelCache) {
        String cacheKey = type + ":" + id;
        if (labelCache.containsKey(cacheKey)) {
            return labelCache.get(cacheKey);
        }

        String label = switch (type) {
            case "user" -> resolveUserLabel(id);
            case "organization" -> resolveOrganizationLabel(id);
            case "team" -> resolveTeamLabel(id);
            case "repository" -> resolveRepositoryLabel(id);
            case "pull_request" -> resolvePullRequestLabel(id);
            case "branch" -> resolveBranchLabel(id);
            default -> id;
        };

        labelCache.put(cacheKey, label);
        return label;
    }

    private String resolveUserLabel(String id) {
        Optional<User> user = parseUuid(id).flatMap(userRepository::findById);
        if (user.isPresent()) {
            return formatUserLabel(user.get());
        }
        return userRepository.findByUsername(id)
                .map(this::formatUserLabel)
                .orElse(id);
    }

    private String formatUserLabel(User user) {
        if (hasText(user.getDisplayName())) {
            return user.getDisplayName() + " (@" + user.getUsername() + ")";
        }
        return "@" + user.getUsername();
    }

    private String resolveOrganizationLabel(String id) {
        Optional<com.gitty.api.entity.Organization> organization = parseUuid(id)
                .flatMap(organizationRepository::findById);
        if (organization.isPresent()) {
            com.gitty.api.entity.Organization org = organization.get();
            return hasText(org.getDisplayName()) ? org.getDisplayName() : org.getName();
        }
        return organizationRepository.findByName(id)
                .map(org -> hasText(org.getDisplayName()) ? org.getDisplayName() : org.getName())
                .orElse(id);
    }

    private String resolveTeamLabel(String id) {
        return parseUuid(id)
                .flatMap(teamRepository::findById)
                .map(com.gitty.api.entity.Team::getName)
                .orElse(id);
    }

    private String resolveRepositoryLabel(String id) {
        return parseUuid(id)
                .flatMap(repositoryRepository::findById)
                .map(repo -> repo.getOrganization().getName() + "/" + repo.getName())
                .orElse(id);
    }

    private String resolvePullRequestLabel(String id) {
        return parseUuid(id)
                .flatMap(pullRequestRepository::findById)
                .map(pr -> {
                    com.gitty.api.entity.Repository repo = pr.getRepository();
                    return repo.getOrganization().getName() + "/" + repo.getName() + "#" + pr.getPrNumber();
                })
                .orElse(id);
    }

    private String resolveBranchLabel(String id) {
        return parseUuid(id)
                .flatMap(branchProtectionRuleRepository::findById)
                .map(rule -> {
                    com.gitty.api.entity.Repository repo = rule.getRepository();
                    return rule.getBranchPattern() + " (" + repo.getOrganization().getName() + "/" + repo.getName() + ")";
                })
                .orElse(id);
    }

    private Optional<UUID> parseUuid(String value) {
        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private SpiceDBRelationship parseRelationshipId(String relationshipId) {
        // Format: "type:id#relation@subjectType:subjectId" or "type:id#relation@subjectType:subjectId#subjectRelation"
        try {
            String[] mainParts = relationshipId.split("@", 2);
            String resourcePart = mainParts[0]; // type:id#relation
            String subjectPart = mainParts[1];   // subjectType:subjectId or subjectType:subjectId#subjectRelation

            String[] resourceSplit = resourcePart.split("#", 2);
            String[] resourceRef = resourceSplit[0].split(":", 2);
            String relation = resourceSplit[1];

            String subjectRelation = null;
            if (subjectPart.contains("#")) {
                String[] subjectSplit = subjectPart.split("#", 2);
                subjectPart = subjectSplit[0];
                subjectRelation = subjectSplit[1];
            }
            String[] subjectRef = subjectPart.split(":", 2);

            return SpiceDBRelationship.builder()
                    .resourceType(resourceRef[0])
                    .resourceId(resourceRef[1])
                    .relation(relation)
                    .subjectType(subjectRef[0])
                    .subjectId(subjectRef[1])
                    .subjectRelation(subjectRelation)
                    .build();
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid relationship ID format: " + relationshipId);
        }
    }

    private AssertionResponse toAssertionResponse(PlaygroundAssertion assertion) {
        UserResponse userResponse = null;
        if (assertion.getCreatedBy() != null) {
            User u = assertion.getCreatedBy();
            userResponse = new UserResponse(u.getId(), u.getUsername(), u.getEmail(),
                    u.getDisplayName(), u.getAvatarUrl(), u.getCreatedAt());
        }
        return new AssertionResponse(
                assertion.getId(),
                assertion.getAssertionType(),
                assertion.getSubject(),
                assertion.getPermission(),
                assertion.getResource(),
                assertion.getDescription(),
                userResponse,
                assertion.getCreatedAt()
        );
    }
}
