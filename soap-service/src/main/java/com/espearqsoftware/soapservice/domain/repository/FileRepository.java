package com.espearqsoftware.soapservice.domain.repository;

import com.espearqsoftware.soapservice.domain.entity.FileEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, String> {

    Page<FileEntity> findByUserId(String userId, Pageable pageable);

    List<FileEntity> findByStatus(String status);

    @Query("SELECT COUNT(f) FROM FileEntity f WHERE f.status = :status")
    long countByStatus(String status);

    @Query("SELECT AVG(f.size) FROM FileEntity f")
    Double averageFileSize();
}
