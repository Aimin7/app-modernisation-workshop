package com.microsoft.migration.assets;

import com.azure.spring.messaging.servicebus.core.ServiceBusTemplate;
import com.azure.core.http.rest.PagedIterable;
import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobItemProperties;
import com.microsoft.migration.assets.repository.ImageMetadataRepository;
import com.microsoft.migration.assets.service.BlobStorageService;
import com.microsoft.migration.assets.service.StorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.Stream;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
        "spring.datasource.azure.passwordless-enabled=false",
        "spring.cloud.azure.credential.managed-identity-enabled=false",
        "spring.cloud.azure.servicebus.namespace=mock-namespace",
        "spring.cloud.azure.storage.blob.endpoint=https://mock.invalid",
        "azure.storage.blob.container-name=assets"
})
@Import(WebContextTest.MockServices.class)
class WebContextTest {
    @Autowired StorageService storageService;
    @Autowired MockMvc mvc;
    @Autowired BlobContainerClient container;
    @Autowired ServiceBusTemplate serviceBus;

    @Test
    void applicationUsesBlobStorageWithoutRealServices() {
        assertInstanceOf(BlobStorageService.class, storageService);
    }

    @Test
    void uploadAndEmptyListWorkThroughMvcWithMockedServices() throws Exception {
        BlobClient blob = mock(BlobClient.class);
        when(container.getBlobClient(anyString())).thenReturn(blob);
        mvc.perform(multipart("/storage/upload").file(
                new MockMultipartFile("file", "photo.png", "image/png", new byte[]{1, 2, 3})))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/storage"));
        verify(serviceBus).send(eq("image-processing"), any());
        @SuppressWarnings("unchecked")
        PagedIterable<BlobItem> empty = mock(PagedIterable.class);
        when(empty.stream()).thenReturn(Stream.empty());
        when(container.listBlobs()).thenReturn(empty);
        mvc.perform(get("/storage")).andExpect(status().isOk()).andExpect(view().name("list"));
    }

    @Test
    void rendersImageWithReservedCharactersAsAnEncodedPathSegment() throws Exception {
        BlobItem item = mock(BlobItem.class);
        BlobItemProperties properties = mock(BlobItemProperties.class);
        when(item.getName()).thenReturn("my photo?.png");
        when(item.getProperties()).thenReturn(properties);
        when(properties.getLastModified()).thenReturn(OffsetDateTime.now());
        when(properties.getContentLength()).thenReturn(3L);
        @SuppressWarnings("unchecked")
        PagedIterable<BlobItem> listing = mock(PagedIterable.class);
        when(listing.stream()).thenReturn(Stream.of(item));
        when(container.listBlobs()).thenReturn(listing);
        mvc.perform(get("/storage"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/storage/view/my%20photo%3F.png")));
    }

    @Test
    void imageDownloadRunsFileOperationInterceptor() throws Exception {
        BlobClient blob = mock(BlobClient.class);
        when(container.getBlobClient("photo.png")).thenReturn(blob);
        when(blob.exists()).thenReturn(true);
        when(blob.downloadContent()).thenReturn(BinaryData.fromBytes(new byte[]{1, 2, 3}));
        var result = mvc.perform(get("/storage/view/photo.png"))
                .andExpect(status().isOk()).andReturn();
        assertNotNull(result.getRequest().getAttribute("startTime"));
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
        ServiceBusTemplate serviceBusTemplate() {
            return mock(ServiceBusTemplate.class);
        }
    }
}
