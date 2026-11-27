package com.microsoft.migration.assets.service;

import com.azure.spring.messaging.servicebus.core.ServiceBusTemplate;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobItem;
import com.microsoft.migration.assets.model.ImageMetadata;
import com.microsoft.migration.assets.model.ImageProcessingMessage;
import com.microsoft.migration.assets.model.S3StorageItem;
import com.microsoft.migration.assets.repository.ImageMetadataRepository;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.microsoft.migration.assets.config.ServiceBusConfig.IMAGE_PROCESSING_QUEUE;

@Service
public class BlobStorageService implements StorageService {
    private final BlobContainerClient container;
    private final ServiceBusTemplate serviceBus;
    private final ImageMetadataRepository metadata;
    private final boolean dev;

    public BlobStorageService(BlobContainerClient container, ServiceBusTemplate serviceBus,
            ImageMetadataRepository metadata, Environment environment) {
        this.container = container;
        this.serviceBus = serviceBus;
        this.metadata = metadata;
        this.dev = environment.acceptsProfiles(Profiles.of("dev"));
    }

    @Override
    public List<S3StorageItem> listObjects() {
        Map<String, ImageMetadata> rows = dev ? Map.of() : metadata.findAll().stream()
                .collect(Collectors.toMap(ImageMetadata::getS3Key, Function.identity(), (a, b) -> a));
        return container.listBlobs().stream().map(blob -> toItem(blob, rows)).toList();
    }

    private S3StorageItem toItem(BlobItem blob, Map<String, ImageMetadata> rows) {
        String key = blob.getName();
        Instant modified = blob.getProperties().getLastModified() == null ? null
                : blob.getProperties().getLastModified().toInstant();
        ImageMetadata row = rows.get(key);
        Instant uploaded = dev && blob.getProperties().getCreationTime() != null
                ? blob.getProperties().getCreationTime().toInstant()
                : row != null && row.getUploadedAt() != null
                        ? row.getUploadedAt().atZone(ZoneId.systemDefault()).toInstant()
                        : modified;
        Long size = blob.getProperties().getContentLength();
        return new S3StorageItem(key, key, size == null ? 0 : size, modified, uploaded, generateUrl(key));
    }

    @Override
    public void uploadObject(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IOException("Failed to store empty file");
        }
        String filename = BlobKeyValidator.validate(file.getOriginalFilename());
        String key = UUID.randomUUID() + "-" + filename;
        BlobClient blob = container.getBlobClient(key);
        try (InputStream input = file.getInputStream()) {
            blob.upload(input, file.getSize(), false);
        }
        if (file.getContentType() != null) {
            blob.setHttpHeaders(new BlobHttpHeaders().setContentType(file.getContentType()));
        }
        if (!dev) {
            ImageMetadata row = new ImageMetadata();
            row.setId(UUID.randomUUID().toString());
            row.setFilename(filename);
            row.setContentType(file.getContentType());
            row.setSize(file.getSize());
            row.setS3Key(key);
            row.setS3Url(generateUrl(key));
            metadata.save(row);
        }
        ImageProcessingMessage message = new ImageProcessingMessage(key, file.getContentType(), getStorageType(), file.getSize());
        serviceBus.send(IMAGE_PROCESSING_QUEUE, MessageBuilder.withPayload(message).build());
    }

    @Override
    public InputStream getObject(String key) throws IOException {
        BlobClient blob = container.getBlobClient(BlobKeyValidator.validate(key));
        if (!blob.exists()) {
            throw new FileNotFoundException("Image not found");
        }
        return blob.downloadContent().toStream();
    }

    @Override
    public void deleteObject(String key) throws IOException {
        key = BlobKeyValidator.validate(key);
        if (!container.getBlobClient(key).deleteIfExists() && dev) {
            throw new FileNotFoundException("Image not found");
        }
        container.getBlobClient(getThumbnailKey(key)).deleteIfExists();
        if (!dev) {
            String originalKey = key;
            metadata.findAll().stream().filter(row -> originalKey.equals(row.getS3Key()))
                    .findFirst().ifPresent(metadata::delete);
        }
    }

    @Override
    public String getStorageType() {
        return dev ? "local" : "s3";
    }
}
