package com.espearqsoftware.coreapi.infrastructure.persistence.repository;

import com.espearqsoftware.coreapi.domain.entity.FileEntity;
import com.espearqsoftware.coreapi.domain.entity.FileStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, String> {

    // ============ Find Methods ============

    Optional<FileEntity> findByHash(String hash);

    Page<FileEntity> findByUserId(String userId, Pageable pageable);

    List<FileEntity> findByUserIdAndStatus(String userId, FileStatus status);

    @Query("SELECT f FROM FileEntity f WHERE f.userId = :userId ORDER BY f.uploadDate DESC")
    List<FileEntity> findAllByUserOrderByUploadDateDesc(@Param("userId") String userId);

    @Query("SELECT f FROM FileEntity f WHERE f.status = :status ORDER BY f.uploadDate DESC")
    List<FileEntity> findByStatusOrderByUploadDateDesc(@Param("status") FileStatus status);

    // ============ Existence Checks ============

    boolean existsByHash(String hash);

    boolean existsByIdAndUserId(String id, String userId);

    // ============ Statistics ============

    @Query("SELECT COUNT(f) FROM FileEntity f WHERE f.userId = :userId")
    long countByUserId(@Param("userId") String userId);

    @Query("SELECT COALESCE(SUM(f.size), 0) FROM FileEntity f WHERE f.userId = :userId")
    long sumFileSizeByUserId(@Param("userId") String userId);
}
