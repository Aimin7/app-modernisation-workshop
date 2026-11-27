package com.microsoft.migration.assets.service;

import com.azure.core.util.BinaryData;
import com.azure.spring.messaging.servicebus.core.ServiceBusTemplate;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.microsoft.migration.assets.model.ImageMetadata;
import com.microsoft.migration.assets.model.ImageProcessingMessage;
import com.microsoft.migration.assets.repository.ImageMetadataRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.messaging.Message;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BlobStorageServiceTest {
    private final BlobContainerClient container = mock(BlobContainerClient.class);
    private final BlobClient blob = mock(BlobClient.class);
    private final ServiceBusTemplate bus = mock(ServiceBusTemplate.class);
    private final ImageMetadataRepository metadata = mock(ImageMetadataRepository.class);

    @Test
    void devUploadPublishesLocalMessageWithoutDatabaseWrite() throws Exception {
        when(container.getBlobClient(anyString())).thenReturn(blob);
        BlobStorageService service = service(true);
        service.uploadObject(file("photo.png"));

        verify(blob).upload(any(), eq(3L), eq(false));
        verifyNoInteractions(metadata);
        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);
        verify(bus).send(eq("image-processing"), sent.capture());
        ImageProcessingMessage message = (ImageProcessingMessage) sent.getValue().getPayload();
        assertTrue(message.getKey().endsWith("-photo.png"));
        assertEquals("local", message.getStorageType());
        assertEquals(3L, message.getSize());
    }

    @Test
    void devSameNameUploadsUseDifferentKeys() throws Exception {
        when(container.getBlobClient(anyString())).thenReturn(blob);
        BlobStorageService service = service(true);
        service.uploadObject(file("photo.png"));
        service.uploadObject(file("photo.png"));
        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);
        verify(bus, times(2)).send(eq("image-processing"), sent.capture());
        ImageProcessingMessage first = (ImageProcessingMessage) sent.getAllValues().get(0).getPayload();
        ImageProcessingMessage second = (ImageProcessingMessage) sent.getAllValues().get(1).getPayload();
        assertNotEquals(first.getKey(), second.getKey());
        verifyNoInteractions(metadata);
    }

    @Test
    void nonDevStoresMetadataBeforePublishingAndKeepsS3Contract() throws Exception {
        when(container.getBlobClient(anyString())).thenReturn(blob);
        service(false).uploadObject(file("photo.png"));

        InOrder order = inOrder(metadata, bus);
        ArgumentCaptor<ImageMetadata> row = ArgumentCaptor.forClass(ImageMetadata.class);
        order.verify(metadata).save(row.capture());
        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);
        order.verify(bus).send(eq("image-processing"), sent.capture());
        ImageProcessingMessage message = (ImageProcessingMessage) sent.getValue().getPayload();
        assertEquals("s3", message.getStorageType());
        assertEquals(row.getValue().getS3Key(), message.getKey());
        assertTrue(message.getKey().endsWith("-photo.png"));
    }

    @Test
    void invalidKeysAndEmptyUploadsNeverReachCloud() {
        BlobStorageService service = service(true);
        assertThrows(IOException.class, () -> service.uploadObject(file("../outside.png")));
        assertThrows(IOException.class, () -> service.uploadObject(new MockMultipartFile("file", "x.png", "image/png", new byte[0])));
        assertThrows(IOException.class, () -> service.getObject("/outside.png"));
        assertThrows(IOException.class, () -> service.deleteObject("..\\outside.png"));
        verifyNoInteractions(container, bus, metadata);
    }

    @Test
    void viewAndDeleteUsePrivateBlobClients() throws Exception {
        BlobClient thumbnail = mock(BlobClient.class);
        when(container.getBlobClient("photo.png")).thenReturn(blob);
        when(container.getBlobClient("photo_thumbnail.png")).thenReturn(thumbnail);
        when(blob.exists()).thenReturn(true);
        when(blob.downloadContent()).thenReturn(BinaryData.fromBytes(new byte[]{1, 2, 3}));
        when(blob.deleteIfExists()).thenReturn(true);
        BlobStorageService service = service(true);
        try (var stream = service.getObject("photo.png")) {
            assertArrayEquals(new byte[]{1, 2, 3}, stream.readAllBytes());
        }
        service.deleteObject("photo.png");
        verify(blob).deleteIfExists();
        verify(thumbnail).deleteIfExists();
        verifyNoInteractions(metadata);
    }

    @Test
    void sendFailureIsNotReportedAsSuccess() {
        when(container.getBlobClient(anyString())).thenReturn(blob);
        doThrow(new IllegalStateException("send failed")).when(bus).send(anyString(), any());
        assertThrows(IllegalStateException.class, () -> service(false).uploadObject(file("photo.png")));
        verify(metadata).save(any());
    }

    private BlobStorageService service(boolean dev) {
        MockEnvironment environment = new MockEnvironment();
        if (dev) environment.setActiveProfiles("dev");
        return new BlobStorageService(container, bus, metadata, environment);
    }

    private MockMultipartFile file(String name) {
        return new MockMultipartFile("file", name, "image/png", new byte[]{1, 2, 3});
    }
}
