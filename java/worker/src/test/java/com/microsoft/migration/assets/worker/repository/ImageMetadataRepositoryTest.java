package com.microsoft.migration.assets.worker.repository;

import com.microsoft.migration.assets.worker.model.ImageMetadata;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.datasource.azure.passwordless-enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ImageMetadataRepositoryTest {
    @Autowired ImageMetadataRepository repository;

    @Test
    void updatesExistingThumbnailButDoesNotRecreateDeletedMetadata() {
        ImageMetadata row = new ImageMetadata();
        row.setId("id");
        row.setS3Key("photo.png");
        repository.saveAndFlush(row);
        assertEquals(1, repository.updateThumbnail("photo.png", "photo_thumbnail.png", "/storage/view/photo_thumbnail.png"));
        repository.flush();
        repository.deleteAll();
        repository.flush();
        assertEquals(0, repository.updateThumbnail("photo.png", "photo_thumbnail.png", "/storage/view/photo_thumbnail.png"));
        assertEquals(0, repository.count());
    }
}
