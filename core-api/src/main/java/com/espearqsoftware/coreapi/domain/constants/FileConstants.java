package com.espearqsoftware.coreapi.domain.constants;

public final class FileConstants {

    private FileConstants() {
        throw new UnsupportedOperationException("La clase no debe ser instanciada");
    }

    // ============ Límite de tamaño de archivo ============
    public static final long MAX_FILE_SIZE = 52428800L; // 50 MB
    public static final long MIN_FILE_SIZE = 1L; // 1 byte

    // ============ Mensajes de error ============
    public static final String FILE_NOT_FOUND_MESSAGE = "Archivo con id %s no encontrado";
    public static final String FILE_EMPTY_MESSAGE = "El archivo no puede estar vacío";
    public static final String FILE_TOO_LARGE_MESSAGE = "El tamaño del archivo excede el tamaño máximo permitido de 50 MB";
    public static final String INVALID_BASE64_MESSAGE = "Datos de archivo codificados en base64 no válidos";
    public static final String INVALID_FILENAME_MESSAGE = "Nombre de archivo no válido";

    // ============ Códigos de error ============
    public static final String FILE_NOT_FOUND_CODE = "FILE_001";
    public static final String INVALID_FILE_CODE = "FILE_002";
    public static final String FILE_SIZE_EXCEEDED_CODE = "FILE_003";
}
