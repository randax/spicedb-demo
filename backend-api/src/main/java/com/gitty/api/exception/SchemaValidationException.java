package com.gitty.api.exception;

import com.gitty.api.dto.playground.ValidationError;

import java.util.List;

public class SchemaValidationException extends RuntimeException {

    private final List<ValidationError> validationErrors;

    public SchemaValidationException(List<ValidationError> validationErrors) {
        super("Schema validation failed with " + validationErrors.size() + " error(s)");
        this.validationErrors = validationErrors;
    }

    public List<ValidationError> getValidationErrors() {
        return validationErrors;
    }
}
