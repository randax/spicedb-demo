package com.gitty.api.dto.organization;

public enum OrganizationRole {
    OWNER("owner"),
    ADMIN("admin"),
    MEMBER("member"),
    BILLING("billing");

    private final String relation;

    OrganizationRole(String relation) {
        this.relation = relation;
    }

    public String toRelation() {
        return relation;
    }

    public static OrganizationRole fromRelation(String relation) {
        for (OrganizationRole role : values()) {
            if (role.relation.equals(relation)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown organization relation: " + relation);
    }
}
