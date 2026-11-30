package com.techbookstore.app.exception;

public class ResourceNotFoundException extends RuntimeException {

    private final String errorCode;

    public ResourceNotFoundException(String message) {
        super(message);
        this.errorCode = "RESOURCE_NOT_FOUND";
    }

    public ResourceNotFoundException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ResourceNotFoundException(String resourceName, Object identifier) {
        super(resourceName + " not found with ID: " + identifier);
        this.errorCode = resourceName.toUpperCase().replace(" ", "_") + "_NOT_FOUND";
    }

    public String getErrorCode() {
        return errorCode;
    }
}
