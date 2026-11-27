package com.microsoft.migration.assets.service;

import com.microsoft.migration.assets.model.ImageProcessingMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import com.azure.spring.messaging.servicebus.core.ServiceBusTemplate;
import org.springframework.messaging.Message;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LocalFileStorageServiceTest {
    @TempDir
    Path storage;

    private ServiceBusTemplate serviceBus;
    private LocalFileStorageService service;

    @BeforeEach
    void setUp() throws Exception {
        serviceBus = mock(ServiceBusTemplate.class);
        service = new LocalFileStorageService(serviceBus);
        ReflectionTestUtils.setField(service, "storageDirectory", storage.toString());
        service.init();
    }

    @Test
    void uploadStoresFileAndPublishesLocalMessage() throws Exception {
        byte[] content = {1, 2, 3};
        service.uploadObject(new MockMultipartFile("file", "image.png", "image/png", content));

        assertArrayEquals(content, Files.readAllBytes(storage.resolve("image.png")));
        assertArrayEquals(content, readAll(service.getObject("image.png")));
        assertEquals(1, service.listObjects().size());
        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);
        verify(serviceBus).send(eq("image-processing"), sent.capture());
        ImageProcessingMessage message = (ImageProcessingMessage) sent.getValue().getPayload();
        assertEquals("image.png", message.getKey());
        assertEquals("local", message.getStorageType());
        assertEquals("image/png", message.getContentType());
        assertEquals(content.length, message.getSize());
    }

    @Test
    void deleteRemovesOriginalAndThumbnail() throws Exception {
        Files.write(storage.resolve("image.png"), new byte[]{1});
        Files.write(storage.resolve("image_thumbnail.png"), new byte[]{2});
        service.deleteObject("image.png");
        assertFalse(Files.exists(storage.resolve("image.png")));
        assertFalse(Files.exists(storage.resolve("image_thumbnail.png")));
    }

    @Test
    void rejectsEmptyFileWithoutPublishing() {
        assertThrows(java.io.IOException.class, () ->
                service.uploadObject(new MockMultipartFile("file", "empty.png", "image/png", new byte[0])));
        verifyNoInteractions(serviceBus);
    }

    private static byte[] readAll(java.io.InputStream input) throws Exception {
        try (java.io.InputStream stream = input;
             java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int count;
            while ((count = stream.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            return output.toByteArray();
        }
    }
}
