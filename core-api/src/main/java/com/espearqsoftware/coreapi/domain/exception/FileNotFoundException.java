package com.espearqsoftware.coreapi.domain.exception;

public class FileNotFoundException extends FileException {

    private static final String ERROR_CODE = "FILE_001";
    private static final String MESSAGE_TEMPLATE = "Archivo con id %s no encontrado";

    public FileNotFoundException(String fileId) {
        super(String.format(MESSAGE_TEMPLATE, fileId), ERROR_CODE);
    }
}
