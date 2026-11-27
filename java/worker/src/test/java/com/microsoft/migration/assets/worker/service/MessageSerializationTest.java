package com.microsoft.migration.assets.worker.service;

import com.azure.core.util.BinaryData;
import com.azure.messaging.servicebus.ServiceBusReceivedMessage;
import com.azure.spring.messaging.servicebus.implementation.support.converter.ServiceBusMessageConverter;
import com.microsoft.migration.assets.worker.model.ImageProcessingMessage;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class MessageSerializationTest {
    @Test
    void workerReadsWebMessageContract() {
        ServiceBusReceivedMessage received = mock(ServiceBusReceivedMessage.class);
        when(received.getBody()).thenReturn(BinaryData.fromString(
                "{\"key\":\"photo.png\",\"contentType\":\"image/png\",\"storageType\":\"s3\",\"size\":3}"));
        when(received.getApplicationProperties()).thenReturn(Map.of());
        ImageProcessingMessage payload = new ServiceBusMessageConverter()
                .toMessage(received, ImageProcessingMessage.class).getPayload();
        assertEquals("photo.png", payload.getKey());
        assertEquals("image/png", payload.getContentType());
        assertEquals("s3", payload.getStorageType());
        assertEquals(3L, payload.getSize());
    }
}
