package com.microsoft.migration.assets.worker;

import com.azure.messaging.servicebus.ServiceBusProcessorClient;
import com.azure.spring.messaging.servicebus.core.ServiceBusProcessorFactory;
import com.azure.spring.messaging.servicebus.core.properties.ServiceBusContainerProperties;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.microsoft.migration.assets.worker.repository.ImageMetadataRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
        "spring.datasource.azure.passwordless-enabled=false",
        "spring.cloud.azure.credential.managed-identity-enabled=false",
        "spring.cloud.azure.servicebus.namespace=mock-namespace",
        "spring.cloud.azure.storage.blob.endpoint=https://mock.invalid",
        "azure.storage.blob.container-name=assets"
})
@Import(WorkerContextTest.MockServices.class)
class WorkerContextTest {
    @Autowired ServiceBusProcessorClient processor;

    @Test
    void applicationStartsListenerWithoutRealServices() {
        verify(processor).start();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class MockServices {
        @Bean
        BlobServiceClient blobServiceClient() {
            BlobServiceClient client = mock(BlobServiceClient.class);
            when(client.getBlobContainerClient(anyString())).thenReturn(mock(BlobContainerClient.class));
            return client;
        }

        @Bean
        ImageMetadataRepository imageMetadataRepository() {
            return mock(ImageMetadataRepository.class);
        }

        @Bean
        ServiceBusProcessorClient processor() {
            return mock(ServiceBusProcessorClient.class);
        }

        @Bean
        ServiceBusProcessorFactory serviceBusProcessorFactory(ServiceBusProcessorClient processor) {
            ServiceBusProcessorFactory factory = mock(ServiceBusProcessorFactory.class);
            when(factory.createProcessor(eq("image-processing"), any(ServiceBusContainerProperties.class)))
                    .thenReturn(processor);
            return factory;
        }
    }
}
