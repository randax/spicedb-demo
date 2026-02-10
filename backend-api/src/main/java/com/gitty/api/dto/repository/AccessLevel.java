package com.gitty.api.dto.repository;

public enum AccessLevel {
    ADMIN("admin"),
    WRITE("write"),
    READ("read");

    private final String relation;

    AccessLevel(String relation) {
        this.relation = relation;
    }

    public String toRelation() {
        return relation;
    }

    public static AccessLevel fromRelation(String relation) {
        for (AccessLevel level : values()) {
            if (level.relation.equals(relation)) {
                return level;
            }
        }
        throw new IllegalArgumentException("Unknown access level relation: " + relation);
    }
}
