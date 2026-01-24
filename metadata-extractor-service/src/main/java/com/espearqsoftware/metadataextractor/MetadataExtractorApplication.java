package com.espearqsoftware.metadataextractor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@SpringBootApplication
@EnableJpaRepositories(basePackages = "com.espearqsoftware.metadataextractor.infrastructure.persistence.jpa")
@EnableMongoRepositories(basePackages = "com.espearqsoftware.metadataextractor.infrastructure.persistence.mongo")
@EnableMongoAuditing
public class MetadataExtractorApplication {

    public static void main(String[] args) {
        SpringApplication.run(MetadataExtractorApplication.class, args);
    }
}
