package com.microsoft.migration.assets.worker.config;

import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BlobStorageConfig {
    @Bean
    BlobContainerClient blobContainerClient(BlobServiceClient client,
            @Value("${azure.storage.blob.container-name}") String name) {
        return client.getBlobContainerClient(name);
    }
}
