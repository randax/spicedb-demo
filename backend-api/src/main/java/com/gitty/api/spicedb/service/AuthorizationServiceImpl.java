package com.gitty.api.spicedb.service;

import com.authzed.api.v1.CheckPermissionRequest;
import com.authzed.api.v1.CheckPermissionResponse;
import com.authzed.api.v1.Consistency;
import com.authzed.api.v1.LookupResourcesRequest;
import com.authzed.api.v1.LookupResourcesResponse;
import com.authzed.api.v1.LookupSubjectsRequest;
import com.authzed.api.v1.LookupSubjectsResponse;
import com.authzed.api.v1.ObjectReference;
import com.authzed.api.v1.PermissionsServiceGrpc;
import com.authzed.api.v1.SubjectReference;
import com.gitty.api.spicedb.context.AuthorizationContext;
import com.gitty.api.spicedb.model.AuthorizationDecision;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AuthorizationServiceImpl implements AuthorizationService {

    private static final Logger log = LoggerFactory.getLogger(AuthorizationServiceImpl.class);

    private final PermissionsServiceGrpc.PermissionsServiceBlockingStub permissionsStub;

    public AuthorizationServiceImpl(PermissionsServiceGrpc.PermissionsServiceBlockingStub permissionsStub) {
        this.permissionsStub = permissionsStub;
    }

    @Override
    public AuthorizationDecision check(String userId, String permission, String resourceType, String resourceId) {
        return check("user", userId, null, permission, resourceType, resourceId);
    }

    @Override
    public AuthorizationDecision check(String subjectType, String subjectId, String subjectRelation,
                                       String permission, String resourceType, String resourceId) {
        String subjectLabel = subjectType + ":" + subjectId + (subjectRelation != null ? "#" + subjectRelation : "");
        log.debug("Checking permission: {} can {} {}:{}", subjectLabel, permission, resourceType, resourceId);

        long startTime = System.currentTimeMillis();

        try {
            SubjectReference.Builder subjectBuilder = SubjectReference.newBuilder()
                    .setObject(ObjectReference.newBuilder()
                            .setObjectType(subjectType)
                            .setObjectId(subjectId)
                            .build());
            if (subjectRelation != null && !subjectRelation.isEmpty()) {
                subjectBuilder.setOptionalRelation(subjectRelation);
            }

            CheckPermissionRequest request = CheckPermissionRequest.newBuilder()
                    .setConsistency(Consistency.newBuilder().setFullyConsistent(true).build())
                    .setResource(ObjectReference.newBuilder()
                            .setObjectType(resourceType)
                            .setObjectId(resourceId)
                            .build())
                    .setPermission(permission)
                    .setSubject(subjectBuilder.build())
                    .build();

            CheckPermissionResponse response = permissionsStub.checkPermission(request);
            long duration = System.currentTimeMillis() - startTime;

            boolean allowed = response.getPermissionship() ==
                    CheckPermissionResponse.Permissionship.PERMISSIONSHIP_HAS_PERMISSION;

            String reason = allowed
                    ? "Permission granted via SpiceDB relationship resolution"
                    : "No relationship path found for " + subjectLabel + " -> " + permission + " -> " + resourceType + ":" + resourceId;

            AuthorizationDecision decision = AuthorizationDecision.builder()
                    .allowed(allowed)
                    .reason(reason)
                    .durationMs(duration)
                    .subjectId(subjectId)
                    .permission(permission)
                    .resourceType(resourceType)
                    .resourceId(resourceId)
                    .build();

            log.debug("Permission check result: {} {} {} {}:{} -> {} ({}ms)",
                    subjectLabel, allowed ? "CAN" : "CANNOT", permission, resourceType, resourceId, allowed ? "ALLOWED" : "DENIED", duration);

            AuthorizationContext.setLastCheck(decision);
            return decision;

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Permission check failed: {} can {} {}:{} - {}",
                    subjectLabel, permission, resourceType, resourceId, e.getMessage(), e);

            AuthorizationDecision decision = AuthorizationDecision.builder()
                    .allowed(false)
                    .reason("Permission check failed: " + e.getMessage())
                    .durationMs(duration)
                    .subjectId(subjectId)
                    .permission(permission)
                    .resourceType(resourceType)
                    .resourceId(resourceId)
                    .build();

            AuthorizationContext.setLastCheck(decision);
            return decision;
        }
    }

    @Override
    public Map<String, AuthorizationDecision> checkBulk(String userId, String permission, String resourceType, List<String> resourceIds) {
        log.debug("Bulk checking permission: user:{} can {} {} on {} resources",
                userId, permission, resourceType, resourceIds.size());

        Map<String, AuthorizationDecision> results = new LinkedHashMap<>();
        for (String resourceId : resourceIds) {
            results.put(resourceId, check(userId, permission, resourceType, resourceId));
        }

        long allowedCount = results.values().stream().filter(AuthorizationDecision::isAllowed).count();
        log.debug("Bulk check complete: {}/{} resources allowed for user:{}", allowedCount, resourceIds.size(), userId);

        return results;
    }

    @Override
    public List<String> listAuthorized(String userId, String permission, String resourceType) {
        log.debug("Listing authorized resources: user:{} can {} {}", userId, permission, resourceType);

        long startTime = System.currentTimeMillis();

        try {
            LookupResourcesRequest request = LookupResourcesRequest.newBuilder()
                    .setConsistency(Consistency.newBuilder().setFullyConsistent(true).build())
                    .setResourceObjectType(resourceType)
                    .setPermission(permission)
                    .setSubject(SubjectReference.newBuilder()
                            .setObject(ObjectReference.newBuilder()
                                    .setObjectType("user")
                                    .setObjectId(userId)
                                    .build())
                            .build())
                    .build();

            Iterator<LookupResourcesResponse> responseIterator = permissionsStub.lookupResources(request);

            List<String> resourceIds = new ArrayList<>();
            while (responseIterator.hasNext()) {
                LookupResourcesResponse response = responseIterator.next();
                resourceIds.add(response.getResourceObjectId());
            }

            long duration = System.currentTimeMillis() - startTime;
            log.debug("Lookup complete: found {} resources where user:{} can {} {} ({}ms)",
                    resourceIds.size(), userId, permission, resourceType, duration);

            return resourceIds;

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Lookup failed: user:{} can {} {} - {} ({}ms)",
                    userId, permission, resourceType, e.getMessage(), duration, e);
            return List.of();
        }
    }

    @Override
    public List<String> lookupSubjects(String subjectType, String permission, String resourceType, String resourceId) {
        log.debug("Looking up subjects: {}s that can {} {}:{}", subjectType, permission, resourceType, resourceId);

        long startTime = System.currentTimeMillis();

        try {
            LookupSubjectsRequest request = LookupSubjectsRequest.newBuilder()
                    .setConsistency(Consistency.newBuilder().setFullyConsistent(true).build())
                    .setResource(ObjectReference.newBuilder()
                            .setObjectType(resourceType)
                            .setObjectId(resourceId)
                            .build())
                    .setPermission(permission)
                    .setSubjectObjectType(subjectType)
                    .build();

            Iterator<LookupSubjectsResponse> responseIterator = permissionsStub.lookupSubjects(request);

            List<String> subjectIds = new ArrayList<>();
            while (responseIterator.hasNext()) {
                LookupSubjectsResponse response = responseIterator.next();
                subjectIds.add(response.getSubject().getSubjectObjectId());
            }

            long duration = System.currentTimeMillis() - startTime;
            log.debug("Subject lookup complete: found {} {}s that can {} {}:{} ({}ms)",
                    subjectIds.size(), subjectType, permission, resourceType, resourceId, duration);

            return subjectIds;

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Subject lookup failed: {}s that can {} {}:{} - {} ({}ms)",
                    subjectType, permission, resourceType, resourceId, e.getMessage(), duration, e);
            return List.of();
        }
    }
}
