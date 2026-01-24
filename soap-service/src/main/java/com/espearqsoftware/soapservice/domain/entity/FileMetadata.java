package com.espearqsoftware.soapservice.domain.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
import java.time.LocalDateTime;
import java.util.Map;

@Document(collection = "file_metadata")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileMetadata {

    @Id
    private String id;

    @Indexed(unique = true)
    private String fileId;

    private String filename;

    private String contentType;

    private Long size;

    @Indexed
    private LocalDateTime uploadDate;

    private Map<String, Object> extractedMetadata;
}
