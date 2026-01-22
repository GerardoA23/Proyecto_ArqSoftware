package com.espearqsoftware.coreapi.domain.constants;

public final class FileConstants {

    private FileConstants() {
        throw new UnsupportedOperationException("Constants class cannot be instantiated");
    }

    // ============ File Size Limits ============
    public static final long MAX_FILE_SIZE = 52428800L; // 50 MB
    public static final long MIN_FILE_SIZE = 1L; // 1 byte

    // ============ Error Messages ============
    public static final String FILE_NOT_FOUND_MESSAGE = "File with id %s not found";
    public static final String FILE_EMPTY_MESSAGE = "File cannot be empty";
    public static final String FILE_TOO_LARGE_MESSAGE = "File size exceeds maximum allowed size of 50 MB";
    public static final String INVALID_BASE64_MESSAGE = "Invalid base64 encoded file data";
    public static final String INVALID_FILENAME_MESSAGE = "Invalid filename";

    // ============ Error Codes ============
    public static final String FILE_NOT_FOUND_CODE = "FILE_001";
    public static final String INVALID_FILE_CODE = "FILE_002";
    public static final String FILE_SIZE_EXCEEDED_CODE = "FILE_003";
}
