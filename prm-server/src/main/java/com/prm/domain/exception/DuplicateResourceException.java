package com.prm.domain.exception;

/**
 * Thrown when attempting to create a resource that already exists,
 * such as a user with a duplicate username or email.
 */
public class DuplicateResourceException extends RuntimeException {

    private final String resourceType;
    private final String fieldName;
    private final String fieldValue;

    public DuplicateResourceException(String resourceType, String fieldName, String fieldValue) {
        super(String.format("%s already exists with %s: %s", resourceType, fieldName, fieldValue));
        this.resourceType = resourceType;
        this.fieldName = fieldName;
        this.fieldValue = fieldValue;
    }

    public String getResourceType() {
        return resourceType;
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getFieldValue() {
        return fieldValue;
    }
}
