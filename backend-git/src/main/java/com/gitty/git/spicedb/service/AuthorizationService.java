package com.gitty.git.spicedb.service;

import com.gitty.git.spicedb.model.AuthorizationDecision;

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
}
