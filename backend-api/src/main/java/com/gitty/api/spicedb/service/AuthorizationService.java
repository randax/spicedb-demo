package com.gitty.api.spicedb.service;

import com.gitty.api.spicedb.model.AuthorizationDecision;

import java.util.List;
import java.util.Map;

/**
 * Service for checking permissions against SpiceDB.
 *
 * <p>Provides methods to check individual permissions, bulk-check permissions
 * across multiple resources, and list resources a user has access to.</p>
 */
public interface AuthorizationService {

    /**
     * Check if a user has a specific permission on a resource.
     *
     * @param userId       the ID of the user to check
     * @param permission   the permission to check (e.g., "push", "pull", "view")
     * @param resourceType the type of the resource (e.g., "repository", "organization")
     * @param resourceId   the ID of the resource
     * @return an AuthorizationDecision containing the result, reason, and timing
     */
    AuthorizationDecision check(String userId, String permission, String resourceType, String resourceId);

    /**
     * Check if a subject of any type has a specific permission on a resource.
     *
     * @param subjectType     the type of the subject (e.g., "user", "team")
     * @param subjectId       the ID of the subject
     * @param subjectRelation optional relation on the subject (e.g., "member"), may be null
     * @param permission      the permission to check
     * @param resourceType    the type of the resource
     * @param resourceId      the ID of the resource
     * @return an AuthorizationDecision containing the result, reason, and timing
     */
    AuthorizationDecision check(String subjectType, String subjectId, String subjectRelation,
                                String permission, String resourceType, String resourceId);

    /**
     * Bulk-check a user's permission across multiple resources of the same type.
     *
     * @param userId       the ID of the user to check
     * @param permission   the permission to check
     * @param resourceType the type of the resources
     * @param resourceIds  the IDs of the resources to check
     * @return a map of resource ID to AuthorizationDecision
     */
    Map<String, AuthorizationDecision> checkBulk(String userId, String permission, String resourceType, List<String> resourceIds);

    /**
     * List all resource IDs of a given type that a user has a specific permission on.
     *
     * @param userId       the ID of the user
     * @param permission   the permission to check
     * @param resourceType the type of resource to search
     * @return a list of resource IDs the user has the permission on
     */
    List<String> listAuthorized(String userId, String permission, String resourceType);

    /**
     * List all subject IDs of a given type that have a specific permission on a resource.
     *
     * @param subjectType  the type of the subjects to look up (e.g., "user")
     * @param permission   the permission to check (e.g., "effective_member")
     * @param resourceType the type of the resource (e.g., "team")
     * @param resourceId   the ID of the resource
     * @return a list of subject IDs that have the permission on the resource
     */
    List<String> lookupSubjects(String subjectType, String permission, String resourceType, String resourceId);
}
