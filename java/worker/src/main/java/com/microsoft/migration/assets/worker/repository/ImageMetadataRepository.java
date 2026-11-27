package com.microsoft.migration.assets.worker.repository;

import com.microsoft.migration.assets.worker.model.ImageMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface ImageMetadataRepository extends JpaRepository<ImageMetadata, String> {
    @Modifying
    @Transactional
    @Query("update ImageMetadata m set m.thumbnailKey = :thumbnail, m.thumbnailUrl = :url, m.lastModified = CURRENT_TIMESTAMP where m.s3Key = :original")
    int updateThumbnail(@Param("original") String original, @Param("thumbnail") String thumbnail, @Param("url") String url);
}