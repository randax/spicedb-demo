package com.gitty.api.spicedb.model;

import com.authzed.api.v1.ObjectReference;
import com.authzed.api.v1.Relationship;
import com.authzed.api.v1.SubjectReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SpiceDBRelationship {

    private String subjectType;
    private String subjectId;
    private String subjectRelation;
    private String relation;
    private String resourceType;
    private String resourceId;

    public void validate() {
        if (subjectType == null || subjectType.isBlank()) {
            throw new IllegalArgumentException("subjectType is required");
        }
        if (subjectId == null || subjectId.isBlank()) {
            throw new IllegalArgumentException("subjectId is required");
        }
        if (relation == null || relation.isBlank()) {
            throw new IllegalArgumentException("relation is required");
        }
        if (resourceType == null || resourceType.isBlank()) {
            throw new IllegalArgumentException("resourceType is required");
        }
        if (resourceId == null || resourceId.isBlank()) {
            throw new IllegalArgumentException("resourceId is required");
        }
    }

    public Relationship toAuthzedRelationship() {
        validate();
        SubjectReference.Builder subjectBuilder = SubjectReference.newBuilder()
                .setObject(ObjectReference.newBuilder()
                        .setObjectType(subjectType)
                        .setObjectId(subjectId)
                        .build());
        if (subjectRelation != null && !subjectRelation.isBlank()) {
            subjectBuilder.setOptionalRelation(subjectRelation);
        }
        return Relationship.newBuilder()
                .setResource(ObjectReference.newBuilder()
                        .setObjectType(resourceType)
                        .setObjectId(resourceId)
                        .build())
                .setRelation(relation)
                .setSubject(subjectBuilder.build())
                .build();
    }

    @Override
    public String toString() {
        String subject = subjectType + ":" + subjectId;
        if (subjectRelation != null && !subjectRelation.isBlank()) {
            subject += "#" + subjectRelation;
        }
        return resourceType + ":" + resourceId + "#" + relation + "@" + subject;
    }
}
