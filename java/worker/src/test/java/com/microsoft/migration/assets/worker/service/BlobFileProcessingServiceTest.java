package com.microsoft.migration.assets.worker.service;

import com.azure.messaging.servicebus.ServiceBusReceivedMessageContext;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.microsoft.migration.assets.worker.model.ImageProcessingMessage;
import com.microsoft.migration.assets.worker.repository.ImageMetadataRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BlobFileProcessingServiceTest {
    @Test
    void repeatedDeliveryOverwritesSameThumbnailAndUpdatesSameMetadata() throws Exception {
        BlobContainerClient container = mock(BlobContainerClient.class);
        BlobClient original = mock(BlobClient.class);
        BlobClient thumbnail = mock(BlobClient.class);
        ImageMetadataRepository repository = mock(ImageMetadataRepository.class);
        when(container.getBlobClient("photo.png")).thenReturn(original);
        when(original.exists()).thenReturn(true);
        when(container.getBlobClient("photo_thumbnail.png")).thenReturn(thumbnail);
        doAnswer(call -> {
            String destination = call.getArgument(0);
            ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), "png",
                    Path.of(destination).toFile());
            return null;
        }).when(original).downloadToFile(anyString(), eq(true));
        BlobFileProcessingService service = new BlobFileProcessingService(container, repository, new MockEnvironment());
        ServiceBusReceivedMessageContext first = mock(ServiceBusReceivedMessageContext.class);
        ServiceBusReceivedMessageContext second = mock(ServiceBusReceivedMessageContext.class);
        ImageProcessingMessage message = new ImageProcessingMessage("photo.png", "image/png", "s3", 3);

        service.processImage(message, first);
        service.processImage(message, second);

        verify(thumbnail, times(2)).uploadFromFile(anyString(), eq(true));
        verify(repository, times(2)).updateThumbnail("photo.png", "photo_thumbnail.png", "/storage/view/photo_thumbnail.png");
        verify(first).complete();
        verify(second).complete();
    }

    @Test
    void devDoesNotUpdateDatabaseAndRejectsTraversal() throws Exception {
        BlobContainerClient container = mock(BlobContainerClient.class);
        BlobClient thumbnail = mock(BlobClient.class);
        BlobClient original = mock(BlobClient.class);
        when(container.getBlobClient("photo_thumbnail.png")).thenReturn(thumbnail);
        when(container.getBlobClient("photo.png")).thenReturn(original);
        when(original.exists()).thenReturn(true);
        ImageMetadataRepository repository = mock(ImageMetadataRepository.class);
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");
        BlobFileProcessingService service = new BlobFileProcessingService(container, repository, environment);
        Path file = Files.createTempFile("thumbnail", ".png");
        try {
            service.uploadThumbnail(file, "photo_thumbnail.png", "image/png");
            assertThrows(java.io.IOException.class, () -> service.downloadOriginal("../photo.png", file));
            verifyNoInteractions(repository);
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void concurrentDuplicateDeliveriesUseIndependentTemporaryFiles() throws Exception {
            BlobContainerClient container = mock(BlobContainerClient.class);
            BlobClient original = mock(BlobClient.class);
            BlobClient thumbnail = mock(BlobClient.class);
            ImageMetadataRepository repository = mock(ImageMetadataRepository.class);
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("dev");
            when(container.getBlobClient("photo.png")).thenReturn(original);
            when(original.exists()).thenReturn(true);
            when(container.getBlobClient("photo_thumbnail.png")).thenReturn(thumbnail);
            doAnswer(call -> {
                String destination = call.getArgument(0);
                ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), "png", Path.of(destination).toFile());
                return null;
            }).when(original).downloadToFile(anyString(), eq(true));
            doAnswer(call -> {
                String source = call.getArgument(0);
                assertNotNull(ImageIO.read(Path.of(source).toFile()));
                return null;
            }).when(thumbnail).uploadFromFile(anyString(), eq(true));
            BlobFileProcessingService service = new BlobFileProcessingService(container, repository, environment);
            ImageProcessingMessage message = new ImageProcessingMessage("photo.png", "image/png", "local", 3);
            ServiceBusReceivedMessageContext first = mock(ServiceBusReceivedMessageContext.class);
            ServiceBusReceivedMessageContext second = mock(ServiceBusReceivedMessageContext.class);
            try (var executor = Executors.newFixedThreadPool(2)) {
                var one = executor.submit(() -> service.processImage(message, first));
                var two = executor.submit(() -> service.processImage(message, second));
                one.get(10, TimeUnit.SECONDS);
                two.get(10, TimeUnit.SECONDS);
            }
            verify(first).complete();
            verify(second).complete();
            verify(thumbnail, times(2)).uploadFromFile(anyString(), eq(true));
            verifyNoInteractions(repository);
    }

    @Test
    void thumbnailForDeletedOriginalIsRemovedWithoutResurrectingMetadata() throws Exception {
            BlobContainerClient container = mock(BlobContainerClient.class);
            BlobClient original = mock(BlobClient.class);
            BlobClient thumbnail = mock(BlobClient.class);
            when(container.getBlobClient("photo.png")).thenReturn(original);
            when(container.getBlobClient("photo_thumbnail.png")).thenReturn(thumbnail);
            ImageMetadataRepository repository = mock(ImageMetadataRepository.class);
            BlobFileProcessingService service = new BlobFileProcessingService(container, repository, new MockEnvironment());
            Path file = Files.createTempFile("thumbnail", ".png");
            try {
                service.uploadThumbnail(file, "photo_thumbnail.png", "image/png");
                verify(thumbnail).deleteIfExists();
                verifyNoInteractions(repository);
            } finally {
                Files.deleteIfExists(file);
            }
    }
}
