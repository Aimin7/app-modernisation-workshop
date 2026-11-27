package com.microsoft.migration.assets.worker.service;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.microsoft.migration.assets.worker.repository.ImageMetadataRepository;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

@Service
public class BlobFileProcessingService extends AbstractFileProcessingService {
    private final BlobContainerClient container;
    private final ImageMetadataRepository metadata;
    private final boolean dev;

    public BlobFileProcessingService(BlobContainerClient container, ImageMetadataRepository metadata,
            Environment environment) {
        this.container = container;
        this.metadata = metadata;
        this.dev = environment.acceptsProfiles(Profiles.of("dev"));
    }

    @Override
    public void downloadOriginal(String key, Path destination) throws Exception {
        container.getBlobClient(BlobKeyValidator.validate(key)).downloadToFile(destination.toString(), true);
    }

    @Override
    public void uploadThumbnail(Path source, String key, String contentType) throws Exception {
        key = BlobKeyValidator.validate(key);
        BlobClient blob = container.getBlobClient(key);
        blob.uploadFromFile(source.toString(), true);
        if (contentType != null) {
            blob.setHttpHeaders(new BlobHttpHeaders().setContentType(contentType));
        }
        int extension = key.lastIndexOf('.');
        String original = extension > 0
                ? key.substring(0, extension).replaceFirst("_thumbnail$", "") + key.substring(extension)
                : key.replaceFirst("_thumbnail$", "");
        if (!container.getBlobClient(original).exists()) {
            blob.deleteIfExists();
            return;
        }
        if (!dev) {
            metadata.updateThumbnail(original, key, generateUrl(key));
        }
    }

    @Override
    public String getStorageType() {
        return dev ? "local" : "s3";
    }

    @Override
    protected String generateUrl(String key) {
        return "/storage/view/" + UriUtils.encodePathSegment(key, StandardCharsets.UTF_8);
    }
}
