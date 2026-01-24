package com.espearqsoftware.soapservice.presentation.endpoint;

import com.espearqsoftware.soapservice.application.service.FileBusinessService;
import com.espearqsoftware.soapservice.domain.entity.FileEntity;
import com.espearqsoftware.soapservice.domain.entity.FileProcessingLog;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.util.List;
import java.util.Map;

@Endpoint
@RequiredArgsConstructor
@Slf4j
public class FileServiceEndpoint {

    private static final String NAMESPACE_URI = "http://espearqsoftware.com/schemas";

    private final FileBusinessService fileBusinessService;

    // ============ getFileInfo ============

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "getFileInfoRequest")
    @ResponsePayload
    public Element getFileInfo(@RequestPayload Element request) throws Exception {
        log.info("SOAP request: getFileInfo");

        String fileId = request.getElementsByTagNameNS(NAMESPACE_URI, "fileId").item(0).getTextContent();
        Map<String, Object> fileInfo = fileBusinessService.getFileInfo(fileId);

        return buildGetFileInfoResponse(fileInfo);
    }

    // ============ listFiles ============

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "listFilesRequest")
    @ResponsePayload
    public Element listFiles(@RequestPayload Element request) throws Exception {
        log.info("SOAP request: listFiles");

        String userId = request.getElementsByTagNameNS(NAMESPACE_URI, "userId").item(0).getTextContent();
        int page = Integer.parseInt(request.getElementsByTagNameNS(NAMESPACE_URI, "page").item(0).getTextContent());
        int size = Integer.parseInt(request.getElementsByTagNameNS(NAMESPACE_URI, "size").item(0).getTextContent());

        Map<String, Object> response = fileBusinessService.listFiles(userId, page, size);

        return buildListFilesResponse(response);
    }

    // ============ getFilesByStatus ============

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "getFilesByStatusRequest")
    @ResponsePayload
    public Element getFilesByStatus(@RequestPayload Element request) throws Exception {
        log.info("SOAP request: getFilesByStatus");

        String status = request.getElementsByTagNameNS(NAMESPACE_URI, "status").item(0).getTextContent();
        List<FileEntity> files = fileBusinessService.getFilesByStatus(status);

        return buildGetFilesByStatusResponse(files);
    }

    // ============ getProcessingStats ============

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "getProcessingStatsRequest")
    @ResponsePayload
    public Element getProcessingStats(@RequestPayload Element request) throws Exception {
        log.info("SOAP request: getProcessingStats");

        Map<String, Object> stats = fileBusinessService.getProcessingStats();

        return buildGetProcessingStatsResponse(stats);
    }

    // ============ getFileProcessingHistory ============

    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "getFileProcessingHistoryRequest")
    @ResponsePayload
    public Element getFileProcessingHistory(@RequestPayload Element request) throws Exception {
        log.info("SOAP request: getFileProcessingHistory");

        String fileId = request.getElementsByTagNameNS(NAMESPACE_URI, "fileId").item(0).getTextContent();
        Map<String, Object> history = fileBusinessService.getFileProcessingHistory(fileId);

        return buildGetFileProcessingHistoryResponse(history);
    }

    // ============ Response Builders ============

    private Element buildGetFileInfoResponse(Map<String, Object> fileInfo) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        Element response = doc.createElementNS(NAMESPACE_URI, "getFileInfoResponse");
        Element fileInfoElement = doc.createElementNS(NAMESPACE_URI, "fileInfo");

        addElement(doc, fileInfoElement, "fileId", fileInfo.get("fileId"));
        addElement(doc, fileInfoElement, "filename", fileInfo.get("filename"));
        addElement(doc, fileInfoElement, "contentType", fileInfo.get("contentType"));
        addElement(doc, fileInfoElement, "size", fileInfo.get("size"));
        addElement(doc, fileInfoElement, "userId", fileInfo.get("userId"));
        addElement(doc, fileInfoElement, "hash", fileInfo.get("hash"));
        addElement(doc, fileInfoElement, "status", fileInfo.get("status"));
        addElement(doc, fileInfoElement, "tags", fileInfo.get("tags"));
        addElement(doc, fileInfoElement, "originalUrl", fileInfo.get("originalUrl"));
        addElement(doc, fileInfoElement, "encryptedUrl", fileInfo.get("encryptedUrl"));

        @SuppressWarnings("unchecked")
        Map<String, Object> metadata = (Map<String, Object>) fileInfo.get("metadata");
        if (metadata != null && !metadata.isEmpty()) {
            Element metadataElement = doc.createElementNS(NAMESPACE_URI, "metadata");
            for (Map.Entry<String, Object> entry : metadata.entrySet()) {
                addElement(doc, metadataElement, "field", entry.getKey() + "=" + entry.getValue());
            }
            fileInfoElement.appendChild(metadataElement);
        }

        response.appendChild(fileInfoElement);
        return response;
    }

    private Element buildListFilesResponse(Map<String, Object> response) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        Element responseElement = doc.createElementNS(NAMESPACE_URI, "listFilesResponse");

        @SuppressWarnings("unchecked")
        List<FileEntity> files = (List<FileEntity>) response.get("files");
        for (FileEntity file : files) {
            Element fileElement = doc.createElementNS(NAMESPACE_URI, "file");
            addElement(doc, fileElement, "fileId", file.getId());
            addElement(doc, fileElement, "filename", file.getFilename());
            addElement(doc, fileElement, "size", file.getSize());
            addElement(doc, fileElement, "status", file.getStatus());
            responseElement.appendChild(fileElement);
        }

        addElement(doc, responseElement, "totalElements", response.get("totalElements"));
        addElement(doc, responseElement, "totalPages", response.get("totalPages"));
        addElement(doc, responseElement, "currentPage", response.get("currentPage"));

        return responseElement;
    }

    private Element buildGetFilesByStatusResponse(List<FileEntity> files) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        Element response = doc.createElementNS(NAMESPACE_URI, "getFilesByStatusResponse");

        for (FileEntity file : files) {
            Element fileElement = doc.createElementNS(NAMESPACE_URI, "file");
            addElement(doc, fileElement, "fileId", file.getId());
            addElement(doc, fileElement, "filename", file.getFilename());
            addElement(doc, fileElement, "status", file.getStatus());
            response.appendChild(fileElement);
        }

        return response;
    }

    private Element buildGetProcessingStatsResponse(Map<String, Object> stats) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        Element response = doc.createElementNS(NAMESPACE_URI, "getProcessingStatsResponse");
        Element statsElement = doc.createElementNS(NAMESPACE_URI, "stats");

        addElement(doc, statsElement, "totalFiles", stats.get("totalFiles"));
        addElement(doc, statsElement, "pendingFiles", stats.get("pendingFiles"));
        addElement(doc, statsElement, "processingFiles", stats.get("processingFiles"));
        addElement(doc, statsElement, "completedFiles", stats.get("completedFiles"));
        addElement(doc, statsElement, "errorFiles", stats.get("errorFiles"));
        addElement(doc, statsElement, "averageFileSize", stats.get("averageFileSize"));
        addElement(doc, statsElement, "averageProcessingTimeMs", stats.get("averageProcessingTimeMs"));

        response.appendChild(statsElement);
        return response;
    }

    private Element buildGetFileProcessingHistoryResponse(Map<String, Object> history) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        Element response = doc.createElementNS(NAMESPACE_URI, "getFileProcessingHistoryResponse");
        Element historyElement = doc.createElementNS(NAMESPACE_URI, "history");

        addElement(doc, historyElement, "fileId", history.get("fileId"));
        addElement(doc, historyElement, "totalSteps", history.get("totalSteps"));

        @SuppressWarnings("unchecked")
        List<FileProcessingLog> steps = (List<FileProcessingLog>) history.get("steps");
        for (FileProcessingLog step : steps) {
            Element stepElement = doc.createElementNS(NAMESPACE_URI, "step");
            addElement(doc, stepElement, "stage", step.getStage());
            addElement(doc, stepElement, "status", step.getStatus());
            addElement(doc, stepElement, "message", step.getMessage());
            addElement(doc, stepElement, "processingTimeMs", step.getProcessingTimeMs());
            historyElement.appendChild(stepElement);
        }

        response.appendChild(historyElement);
        return response;
    }

    private void addElement(Document doc, Element parent, String name, Object value) {
        if (value != null) {
            Element element = doc.createElementNS(NAMESPACE_URI, name);
            element.setTextContent(value.toString());
            parent.appendChild(element);
        }
    }
}
