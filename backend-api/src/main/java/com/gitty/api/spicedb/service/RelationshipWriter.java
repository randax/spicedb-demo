package com.gitty.api.spicedb.service;

import com.authzed.api.v1.Consistency;
import com.authzed.api.v1.PermissionsServiceGrpc;
import com.authzed.api.v1.ReadRelationshipsRequest;
import com.authzed.api.v1.ReadRelationshipsResponse;
import com.authzed.api.v1.Relationship;
import com.authzed.api.v1.RelationshipFilter;
import com.authzed.api.v1.RelationshipUpdate;
import com.authzed.api.v1.SubjectFilter;
import com.authzed.api.v1.WriteRelationshipsRequest;
import com.authzed.api.v1.WriteRelationshipsResponse;
import com.authzed.api.v1.ZedToken;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Service
public class RelationshipWriter {

    private static final Logger log = LoggerFactory.getLogger(RelationshipWriter.class);

    private final PermissionsServiceGrpc.PermissionsServiceBlockingStub permissionsStub;

    public RelationshipWriter(PermissionsServiceGrpc.PermissionsServiceBlockingStub permissionsStub) {
        this.permissionsStub = permissionsStub;
    }

    public ZedToken write(SpiceDBRelationship relationship) {
        log.debug("SPICEDB_WRITE: Writing relationship {}", relationship);

        relationship.validate();

        WriteRelationshipsRequest request = WriteRelationshipsRequest.newBuilder()
                .addUpdates(RelationshipUpdate.newBuilder()
                        .setOperation(RelationshipUpdate.Operation.OPERATION_TOUCH)
                        .setRelationship(relationship.toAuthzedRelationship())
                        .build())
                .build();

        WriteRelationshipsResponse response = permissionsStub.writeRelationships(request);
        ZedToken token = response.getWrittenAt();

        log.debug("SPICEDB_WRITE: Relationship written successfully: {}", relationship);
        return token;
    }

    public ZedToken write(List<SpiceDBRelationship> relationships) {
        log.debug("SPICEDB_WRITE: Writing {} relationships in batch", relationships.size());

        long startTime = System.currentTimeMillis();

        WriteRelationshipsRequest.Builder requestBuilder = WriteRelationshipsRequest.newBuilder();
        for (SpiceDBRelationship relationship : relationships) {
            relationship.validate();
            requestBuilder.addUpdates(RelationshipUpdate.newBuilder()
                    .setOperation(RelationshipUpdate.Operation.OPERATION_TOUCH)
                    .setRelationship(relationship.toAuthzedRelationship())
                    .build());
        }

        WriteRelationshipsResponse response = permissionsStub.writeRelationships(requestBuilder.build());
        ZedToken token = response.getWrittenAt();

        long duration = System.currentTimeMillis() - startTime;
        log.debug("SPICEDB_WRITE: Batch write of {} relationships completed ({}ms)", relationships.size(), duration);

        return token;
    }

    public void delete(SpiceDBRelationship relationship) {
        log.debug("SPICEDB_DELETE: Deleting relationship {}", relationship);

        relationship.validate();

        WriteRelationshipsRequest request = WriteRelationshipsRequest.newBuilder()
                .addUpdates(RelationshipUpdate.newBuilder()
                        .setOperation(RelationshipUpdate.Operation.OPERATION_DELETE)
                        .setRelationship(relationship.toAuthzedRelationship())
                        .build())
                .build();

        permissionsStub.writeRelationships(request);

        log.debug("SPICEDB_DELETE: Relationship deleted successfully: {}", relationship);
    }

    public void delete(List<SpiceDBRelationship> relationships) {
        log.debug("SPICEDB_DELETE: Deleting {} relationships in batch", relationships.size());

        long startTime = System.currentTimeMillis();

        WriteRelationshipsRequest.Builder requestBuilder = WriteRelationshipsRequest.newBuilder();
        for (SpiceDBRelationship relationship : relationships) {
            relationship.validate();
            requestBuilder.addUpdates(RelationshipUpdate.newBuilder()
                    .setOperation(RelationshipUpdate.Operation.OPERATION_DELETE)
                    .setRelationship(relationship.toAuthzedRelationship())
                    .build());
        }

        permissionsStub.writeRelationships(requestBuilder.build());

        long duration = System.currentTimeMillis() - startTime;
        log.debug("SPICEDB_DELETE: Batch delete of {} relationships completed ({}ms)", relationships.size(), duration);
    }

    public List<SpiceDBRelationship> readRelationships(String resourceType, String resourceId, String subjectType) {
        log.debug("SPICEDB_READ: Reading relationships for {}:{} with subject type {}", resourceType, resourceId, subjectType);

        long startTime = System.currentTimeMillis();

        RelationshipFilter.Builder filterBuilder = RelationshipFilter.newBuilder()
                .setResourceType(resourceType)
                .setOptionalResourceId(resourceId);

        if (subjectType != null) {
            filterBuilder.setOptionalSubjectFilter(SubjectFilter.newBuilder()
                    .setSubjectType(subjectType)
                    .build());
        }

        ReadRelationshipsRequest request = ReadRelationshipsRequest.newBuilder()
                .setConsistency(Consistency.newBuilder().setFullyConsistent(true).build())
                .setRelationshipFilter(filterBuilder.build())
                .build();

        Iterator<ReadRelationshipsResponse> responseIterator = permissionsStub.readRelationships(request);

        List<SpiceDBRelationship> results = new ArrayList<>();
        while (responseIterator.hasNext()) {
            ReadRelationshipsResponse response = responseIterator.next();
            Relationship rel = response.getRelationship();
            String optionalRelation = rel.getSubject().getOptionalRelation();
            results.add(SpiceDBRelationship.builder()
                    .resourceType(rel.getResource().getObjectType())
                    .resourceId(rel.getResource().getObjectId())
                    .relation(rel.getRelation())
                    .subjectType(rel.getSubject().getObject().getObjectType())
                    .subjectId(rel.getSubject().getObject().getObjectId())
                    .subjectRelation(optionalRelation.isEmpty() ? null : optionalRelation)
                    .build());
        }

        long duration = System.currentTimeMillis() - startTime;
        log.debug("SPICEDB_READ: Read {} relationships for {}:{} ({}ms)", results.size(), resourceType, resourceId, duration);

        return results;
    }

    public List<SpiceDBRelationship> readRelationships(String resourceType, String resourceId, String relation, String subjectType) {
        log.debug("SPICEDB_READ: Reading relationships for {}:{}#{} with subject type {}", resourceType, resourceId, relation, subjectType);

        long startTime = System.currentTimeMillis();

        RelationshipFilter.Builder filterBuilder = RelationshipFilter.newBuilder()
                .setResourceType(resourceType)
                .setOptionalResourceId(resourceId)
                .setOptionalRelation(relation);

        if (subjectType != null) {
            filterBuilder.setOptionalSubjectFilter(SubjectFilter.newBuilder()
                    .setSubjectType(subjectType)
                    .build());
        }

        ReadRelationshipsRequest request = ReadRelationshipsRequest.newBuilder()
                .setConsistency(Consistency.newBuilder().setFullyConsistent(true).build())
                .setRelationshipFilter(filterBuilder.build())
                .build();

        Iterator<ReadRelationshipsResponse> responseIterator = permissionsStub.readRelationships(request);

        List<SpiceDBRelationship> results = new ArrayList<>();
        while (responseIterator.hasNext()) {
            ReadRelationshipsResponse response = responseIterator.next();
            Relationship rel = response.getRelationship();
            String optionalRelation = rel.getSubject().getOptionalRelation();
            results.add(SpiceDBRelationship.builder()
                    .resourceType(rel.getResource().getObjectType())
                    .resourceId(rel.getResource().getObjectId())
                    .relation(rel.getRelation())
                    .subjectType(rel.getSubject().getObject().getObjectType())
                    .subjectId(rel.getSubject().getObject().getObjectId())
                    .subjectRelation(optionalRelation.isEmpty() ? null : optionalRelation)
                    .build());
        }

        long duration = System.currentTimeMillis() - startTime;
        log.debug("SPICEDB_READ: Read {} relationships for {}:{}#{} ({}ms)", results.size(), resourceType, resourceId, relation, duration);

        return results;
    }
}
