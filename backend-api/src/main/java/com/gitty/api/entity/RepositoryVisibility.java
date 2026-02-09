package com.gitty.api.entity;

import java.util.Arrays;

public enum RepositoryVisibility {
    PUBLIC("public"),
    PRIVATE("private");

    private final String value;

    RepositoryVisibility(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static RepositoryVisibility fromValue(String value) {
        return Arrays.stream(values())
                .filter(v -> v.value.equals(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown visibility: " + value));
    }
}
