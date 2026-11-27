package com.microsoft.migration.assets.service;

import com.microsoft.migration.assets.model.ImageMetadata;
import com.microsoft.migration.assets.model.ImageProcessingMessage;
import com.microsoft.migration.assets.repository.ImageMetadataRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.azure.spring.messaging.servicebus.core.ServiceBusTemplate;
import org.springframework.messaging.Message;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Utilities;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AwsS3ServiceTest {
    @Test
    void uploadPersistsMetadataAndPublishesS3Message() throws Exception {
        S3Client s3 = mock(S3Client.class);
        ServiceBusTemplate serviceBus = mock(ServiceBusTemplate.class);
        ImageMetadataRepository repository = mock(ImageMetadataRepository.class);
        when(s3.utilities()).thenReturn(S3Utilities.builder().region(Region.US_EAST_1).build());
        AwsS3Service service = new AwsS3Service(s3, serviceBus, repository);
        ReflectionTestUtils.setField(service, "bucketName", "test-bucket");

        service.uploadObject(new MockMultipartFile("file", "image.png", "image/png", new byte[]{1, 2}));

        ArgumentCaptor<ImageMetadata> metadata = ArgumentCaptor.forClass(ImageMetadata.class);
        verify(repository).save(metadata.capture());
        ArgumentCaptor<Message> sent = ArgumentCaptor.forClass(Message.class);
        verify(serviceBus).send(eq("image-processing"), sent.capture());
        ImageProcessingMessage message = (ImageProcessingMessage) sent.getValue().getPayload();
        assertEquals(metadata.getValue().getS3Key(), message.getKey());
        assertEquals("image.png", metadata.getValue().getFilename());
        assertEquals("s3", message.getStorageType());
        assertEquals(2, message.getSize());
    }
}
