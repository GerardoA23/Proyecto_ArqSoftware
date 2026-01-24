package com.espearqsoftware.encryptor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EnableJpaRepositories
public class EncryptorApplication {

    public static void main(String[] args) {
        SpringApplication.run(EncryptorApplication.class, args);
    }
}
