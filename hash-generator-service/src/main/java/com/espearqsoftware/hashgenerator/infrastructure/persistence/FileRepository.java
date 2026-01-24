package com.espearqsoftware.hashgenerator.infrastructure.persistence;

import com.espearqsoftware.hashgenerator.domain.entity.FileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, String> {
}
