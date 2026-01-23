package com.espearqsoftware.coreapi.domain.exception;

public class FileException extends RuntimeException {
    
    private final String errorCode;

    public FileException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public FileException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
