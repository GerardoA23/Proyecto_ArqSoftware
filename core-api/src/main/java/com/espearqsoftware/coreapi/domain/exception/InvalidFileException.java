package com.espearqsoftware.coreapi.domain.exception;

public class InvalidFileException extends FileException {

    private static final String ERROR_CODE = "FILE_002";

    public InvalidFileException(String message) {
        super(message, ERROR_CODE);
    }

    public InvalidFileException(String message, Throwable cause) {
        super(message, ERROR_CODE, cause);
    }
}
