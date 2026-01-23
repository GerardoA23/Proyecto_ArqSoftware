package com.espearqsoftware.coreapi.domain.exception;

public class FileSizeLimitExceededException extends FileException {

    private static final String ERROR_CODE = "FILE_003";
    private static final String MESSAGE_TEMPLATE = "File size %d bytes exceeds maximum allowed size of %d bytes";

    public FileSizeLimitExceededException(long fileSize, long maxSize) {
        super(String.format(MESSAGE_TEMPLATE, fileSize, maxSize), ERROR_CODE);
    }
}
