package com.gitty.api.spicedb.service;

import com.authzed.api.v1.PermissionsServiceGrpc;
import com.authzed.api.v1.RelationshipUpdate;
import com.authzed.api.v1.WriteRelationshipsRequest;
import com.authzed.api.v1.WriteRelationshipsResponse;
import com.authzed.api.v1.ZedToken;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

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
}
