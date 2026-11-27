package com.microsoft.migration.assets.service;

import com.azure.messaging.servicebus.ServiceBusMessage;
import com.azure.spring.messaging.servicebus.implementation.support.converter.ServiceBusMessageConverter;
import com.microsoft.migration.assets.model.ImageProcessingMessage;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.support.MessageBuilder;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MessageSerializationTest {
    @Test
    void serviceBusPayloadKeepsTheWorkerMessageContract() {
        var converter = new ServiceBusMessageConverter();
        var payload = new ImageProcessingMessage("photo.png", "image/png", "s3", 3);
        ServiceBusMessage sent = converter.fromMessage(MessageBuilder.withPayload(payload).build(), ServiceBusMessage.class);
        var json = new ObjectMapper().readTree(sent.getBody().toString());
        assertEquals("photo.png", json.get("key").asString());
        assertEquals("image/png", json.get("contentType").asString());
        assertEquals("s3", json.get("storageType").asString());
        assertEquals(3L, json.get("size").asLong());
    }
}
