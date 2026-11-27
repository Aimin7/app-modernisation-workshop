package com.microsoft.migration.assets.worker.service;

import com.microsoft.migration.assets.worker.model.ImageProcessingMessage;
import com.azure.messaging.servicebus.ServiceBusReceivedMessageContext;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MessageBaselineTest {
    @Test
    void successfulProcessingUploadsThumbnailAndAcknowledges() throws Exception {
        ServiceBusReceivedMessageContext context = mock(ServiceBusReceivedMessageContext.class);
        SuccessfulProcessor processor = new SuccessfulProcessor();
        processor.processImage(new ImageProcessingMessage("image.png", "image/png", "local", 1), context);
        assertEquals("image_thumbnail.png", processor.thumbnailKey);
        assertTrue(processor.validImage);
        verify(context).complete();
        verify(context, never()).abandon();
    }

    @Test
    void differentStorageTypeIsAcknowledgedWithoutDownload() throws Exception {
        ServiceBusReceivedMessageContext context = mock(ServiceBusReceivedMessageContext.class);
        FailingProcessor processor = new FailingProcessor();
        processor.processImage(new ImageProcessingMessage("image.png", "image/png", "s3", 1), context);
        verify(context).complete();
        verify(context, never()).abandon();
    }

    @Test
    void failedDownloadIsAbandonedForRetry() throws Exception {
        ServiceBusReceivedMessageContext context = mock(ServiceBusReceivedMessageContext.class);
        FailingProcessor processor = new FailingProcessor();
        processor.processImage(new ImageProcessingMessage("image.png", "image/png", "local", 1), context);
        verify(context).abandon();
        verify(context, never()).complete();
    }

    @Test
    void malformedMessageIsAbandonedWithoutAccessingStorage() throws Exception {
        ServiceBusReceivedMessageContext context = mock(ServiceBusReceivedMessageContext.class);
        FailingProcessor processor = spy(new FailingProcessor());
        processor.processImage(new ImageProcessingMessage("../image.png", "image/png", "local", 1), context);
        verify(processor, never()).downloadOriginal(any(), any());
        verify(context).abandon();
    }

    @Test
    void repeatedFailuresAreReleasedForBrokerRedelivery() {
        ServiceBusReceivedMessageContext context = mock(ServiceBusReceivedMessageContext.class);
        FailingProcessor processor = new FailingProcessor();
        ImageProcessingMessage message = new ImageProcessingMessage("image.png", "image/png", "local", 1);
        for (int attempt = 0; attempt < 10; attempt++) {
            processor.processImage(message, context);
        }
        verify(context, times(10)).abandon();
        verify(context, never()).complete();
    }

    @Test
    void settlementFailureIsPropagatedAndNotAbandonedAgain() {
        ServiceBusReceivedMessageContext context = mock(ServiceBusReceivedMessageContext.class);
        doThrow(new IllegalStateException("lock lost")).when(context).complete();
        assertThrows(IllegalStateException.class, () -> new SuccessfulProcessor()
                .processImage(new ImageProcessingMessage("image.png", "image/png", "local", 1), context));
        verify(context, never()).abandon();
    }

    @Test
    void veryWideImageProducesNonzeroThumbnailDimensions() throws Exception {
        Path input = Files.createTempFile("wide", ".png");
        Path output = Files.createTempFile("wide-thumb", ".png");
        try {
            ImageIO.write(new BufferedImage(2000, 1, BufferedImage.TYPE_INT_RGB), "png", input.toFile());
            new SuccessfulProcessor().generateThumbnail(input, output);
            BufferedImage image = ImageIO.read(output.toFile());
            assertEquals(600, image.getWidth());
            assertEquals(1, image.getHeight());
        } finally {
            Files.deleteIfExists(input);
            Files.deleteIfExists(output);
        }
    }

    @Test
    void oversizedImageIsRejectedBeforeItsPixelsAreDecoded() throws Exception {
        Path input = Files.createTempFile("oversized", ".png");
        Path output = Files.createTempFile("thumbnail", ".png");
        try {
            ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", input.toFile());
            byte[] png = Files.readAllBytes(input);
            ByteBuffer.wrap(png).putInt(16, 20001).putInt(20, 2000);
            CRC32 crc = new CRC32();
            crc.update(png, 12, 17);
            ByteBuffer.wrap(png).putInt(29, (int) crc.getValue());
            Files.write(input, png);
            IOException error = assertThrows(IOException.class, () -> new SuccessfulProcessor().generateThumbnail(input, output));
            assertTrue(error.getMessage().contains("40 million pixel"));
        } finally {
            Files.deleteIfExists(input);
            Files.deleteIfExists(output);
        }
    }

    private static class FailingProcessor extends AbstractFileProcessingService {
        @Override public String getStorageType() { return "local"; }
        @Override public void downloadOriginal(String key, Path destination) throws Exception { throw new IOException("test"); }
        @Override public void uploadThumbnail(Path source, String key, String contentType) { }
        @Override protected String generateUrl(String key) { return ""; }
    }

    private static class SuccessfulProcessor extends AbstractFileProcessingService {
        private String thumbnailKey;
        private boolean validImage;

        @Override public String getStorageType() { return "local"; }
        @Override public void downloadOriginal(String key, Path destination) throws Exception {
            ImageIO.write(new BufferedImage(320, 240, BufferedImage.TYPE_INT_RGB), "png", destination.toFile());
        }
        @Override public void uploadThumbnail(Path source, String key, String contentType) throws Exception {
            thumbnailKey = key;
            validImage = Files.size(source) > 0 && ImageIO.read(source.toFile()) != null;
        }
        @Override protected String generateUrl(String key) { return ""; }
    }
}
