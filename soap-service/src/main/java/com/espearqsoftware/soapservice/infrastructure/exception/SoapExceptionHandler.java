package com.espearqsoftware.soapservice.infrastructure.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ws.soap.SoapFault;
import org.springframework.ws.soap.SoapFaultDetail;
import org.springframework.ws.soap.server.endpoint.SoapFaultMappingExceptionResolver;
import javax.xml.namespace.QName;
import java.time.LocalDateTime;

@Slf4j
public class SoapExceptionHandler extends SoapFaultMappingExceptionResolver {

    private static final QName ERROR_CODE = new QName("errorCode");
    private static final QName ERROR_MESSAGE = new QName("errorMessage");
    private static final QName TIMESTAMP = new QName("timestamp");

    @Override
    protected void customizeFault(Object endpoint, Exception ex, SoapFault fault) {
        log.error("SOAP Fault occurred: {}", ex.getMessage(), ex);

        SoapFaultDetail detail = fault.addFaultDetail();

        if (ex instanceof IllegalArgumentException) {
            detail.addFaultDetailElement(ERROR_CODE).addText("INVALID_REQUEST");
            detail.addFaultDetailElement(ERROR_MESSAGE).addText(ex.getMessage());
        } else if (ex instanceof SecurityException) {
            detail.addFaultDetailElement(ERROR_CODE).addText("UNAUTHORIZED");
            detail.addFaultDetailElement(ERROR_MESSAGE).addText("Authentication failed: " + ex.getMessage());
        } else if (ex.getClass().getSimpleName().contains("NotFound")) {
            detail.addFaultDetailElement(ERROR_CODE).addText("RESOURCE_NOT_FOUND");
            detail.addFaultDetailElement(ERROR_MESSAGE).addText("Resource not found: " + ex.getMessage());
        } else {
            detail.addFaultDetailElement(ERROR_CODE).addText("INTERNAL_ERROR");
            detail.addFaultDetailElement(ERROR_MESSAGE).addText("An internal error occurred. Please contact support.");
        }

        detail.addFaultDetailElement(TIMESTAMP).addText(LocalDateTime.now().toString());

        log.info("SOAP Fault detail added: errorCode={}", 
            ex instanceof IllegalArgumentException ? "INVALID_REQUEST" : 
            ex instanceof SecurityException ? "UNAUTHORIZED" : "INTERNAL_ERROR");
    }
}
