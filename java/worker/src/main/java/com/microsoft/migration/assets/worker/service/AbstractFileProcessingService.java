package com.microsoft.migration.assets.worker.service;

import com.microsoft.migration.assets.worker.model.ImageProcessingMessage;
import com.microsoft.migration.assets.worker.util.StorageUtil;
import com.azure.messaging.servicebus.ServiceBusReceivedMessageContext;
import com.azure.spring.messaging.servicebus.implementation.core.annotation.ServiceBusListener;
import com.azure.spring.messaging.servicebus.support.ServiceBusMessageHeaders;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.Header;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;

import static com.microsoft.migration.assets.worker.config.ServiceBusConfig.IMAGE_PROCESSING_QUEUE;

@Slf4j
public abstract class AbstractFileProcessingService implements FileProcessor {

    @ServiceBusListener(destination = IMAGE_PROCESSING_QUEUE)
    public void processImage(final ImageProcessingMessage message, 
            @Header(ServiceBusMessageHeaders.RECEIVED_MESSAGE_CONTEXT) ServiceBusReceivedMessageContext context) {
        boolean processingSuccess = false;
        Path tempDir = null;
        Path originalFile = null;
        Path thumbnailFile = null;

        try {
            if (message == null || message.getStorageType() == null) {
                throw new IllegalArgumentException("Invalid image processing message");
            }
            BlobKeyValidator.validate(message.getKey());
            log.info("Processing image: {}", message.getKey());

            tempDir = Files.createTempDirectory("image-processing");
            originalFile = tempDir.resolve("original" + StorageUtil.getExtension(message.getKey()));
            thumbnailFile = tempDir.resolve("thumbnail" + StorageUtil.getExtension(message.getKey()));

            // Only process if message matches our storage type
            if (getStorageType().equals(message.getStorageType())) {
                // Download original file
                downloadOriginal(message.getKey(), originalFile);

                // Generate thumbnail
                generateThumbnail(originalFile, thumbnailFile);

                // Upload thumbnail
                String thumbnailKey = StorageUtil.getThumbnailKey(message.getKey());
                uploadThumbnail(thumbnailFile, thumbnailKey, message.getContentType());

                log.info("Successfully processed image: {}", message.getKey());

                // Mark processing as successful
                processingSuccess = true;
            } else {
                log.debug("Skipping message with storage type: {} (we handle {})",
                    message.getStorageType(), getStorageType());
                // This is not an error, just not for this service, so we can acknowledge
                processingSuccess = true;
            }
        } catch (Exception e) {
            log.error("Failed to process image", e);
        } finally {
            deleteTemporaryFile(originalFile);
            deleteTemporaryFile(thumbnailFile);
            deleteTemporaryFile(tempDir);
        }
        if (processingSuccess) {
            context.complete();
        } else {
            context.abandon();
        }
    }

    private void deleteTemporaryFile(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Failed to remove temporary path {}", path, e);
        }
    }
    
    protected abstract String generateUrl(String key);

    protected void generateThumbnail(Path input, Path output) throws IOException {
        log.info("Generating thumbnail for: {}", input);

        BufferedImage originalImage;
        try (ImageInputStream stream = ImageIO.createImageInputStream(input.toFile())) {
            if (stream == null) {
                throw new IOException("Could not open image file: " + input);
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                throw new IOException("Could not read image file: " + input);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels > 40_000_000L) {
                    throw new IOException("Image exceeds the 40 million pixel limit");
                }
                originalImage = reader.read(0);
            } finally {
                reader.dispose();
            }
        }

        int originalWidth = originalImage.getWidth();
        int originalHeight = originalImage.getHeight();

        // Calculate thumbnail dimensions while preserving aspect ratio
        // Increased size significantly for better clarity (600px max dimension)
        int maxDimension = 600;
        int thumbnailWidth, thumbnailHeight;
        
        double aspectRatio = (double) originalWidth / originalHeight;

        if (originalWidth > originalHeight) {
            thumbnailWidth = maxDimension;
            thumbnailHeight = (int) (maxDimension / aspectRatio);
        } else {
            thumbnailHeight = maxDimension;
            thumbnailWidth = (int) (maxDimension * aspectRatio);
        }
        thumbnailWidth = Math.max(1, thumbnailWidth);
        thumbnailHeight = Math.max(1, thumbnailHeight);

        // Multi-step scaling for higher quality
        // This progressive scaling produces better results than single-step scaling
        BufferedImage resultImage = progressiveScaling(originalImage, thumbnailWidth, thumbnailHeight);

        // Sharpen the image to enhance details
        resultImage = sharpenImage(resultImage);

        // Determine the output format based on the file extension
        String extension = StorageUtil.getExtension(output.toString());
        if (extension.startsWith(".")) {
            extension = extension.substring(1);
        }
        if (extension.isEmpty()) {
            extension = "jpg"; // Default to jpg if no extension found
        }

        // Write the thumbnail with optimized settings for different formats
        if (extension.equalsIgnoreCase("jpg") || extension.equalsIgnoreCase("jpeg")) {
            // For JPEG, we need to set compression quality
            javax.imageio.ImageWriter jpgWriter = javax.imageio.ImageIO.getImageWritersByFormatName("jpg").next();
            try {
                javax.imageio.ImageWriteParam jpgWriteParam = jpgWriter.getDefaultWriteParam();
                jpgWriteParam.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
                jpgWriteParam.setCompressionQuality(0.95f);
                javax.imageio.IIOImage outputImage = new javax.imageio.IIOImage(resultImage, null, null);
                try (javax.imageio.stream.ImageOutputStream outputStream =
                        javax.imageio.ImageIO.createImageOutputStream(output.toFile())) {
                    jpgWriter.setOutput(outputStream);
                    jpgWriter.write(null, outputImage, jpgWriteParam);
                }
            } finally {
                jpgWriter.dispose();
            }
        } else {
            // For PNG, use compression level 0 (no compression) for best quality
            javax.imageio.ImageWriteParam pngWriteParam = null;
            if (extension.equalsIgnoreCase("png")) {
                javax.imageio.ImageWriter pngWriter = ImageIO.getImageWritersByFormatName("png").next();
                try {
                    pngWriteParam = pngWriter.getDefaultWriteParam();
                    if (pngWriteParam.canWriteCompressed()) {
                        pngWriteParam.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
                        pngWriteParam.setCompressionType("Deflate");
                        pngWriteParam.setCompressionQuality(0.0f);
                        javax.imageio.IIOImage outputImage = new javax.imageio.IIOImage(resultImage, null, null);
                        try (javax.imageio.stream.ImageOutputStream outputStream =
                                javax.imageio.ImageIO.createImageOutputStream(output.toFile())) {
                            pngWriter.setOutput(outputStream);
                            pngWriter.write(null, outputImage, pngWriteParam);
                        }
                    } else if (!ImageIO.write(resultImage, extension, output.toFile())) {
                        throw new IOException("Unsupported thumbnail format: " + extension);
                    }
                } finally {
                    pngWriter.dispose();
                }
            } else {
                if (!ImageIO.write(resultImage, extension, output.toFile())) {
                    throw new IOException("Unsupported thumbnail format: " + extension);
                }
            }
        }

        log.info("Successfully generated thumbnail: {}", output);
    }
    
    /**
     * Performs progressive scaling of the image for better quality.
     * This method gradually scales down the image in multiple steps rather than all at once.
     */
    private BufferedImage progressiveScaling(BufferedImage source, int targetWidth, int targetHeight) {
        // Current dimensions
        int currentWidth = source.getWidth();
        int currentHeight = source.getHeight();
        
        // Don't scale up images that are already smaller than target size
        if (currentWidth <= targetWidth && currentHeight <= targetHeight) {
            return source;
        }
        
        // Use a multi-step approach for higher quality
        BufferedImage result = source;
        
        // Scale down in multiple steps for better quality (not more than 50% each step)
        while (currentWidth > targetWidth * 1.5 || currentHeight > targetHeight * 1.5) {
            int newWidth = Math.max(currentWidth / 2, targetWidth);
            int newHeight = Math.max(currentHeight / 2, targetHeight);
            
            result = scaleImage(result, newWidth, newHeight);
            
            currentWidth = newWidth;
            currentHeight = newHeight;
        }
        
        // Final scaling to exact target dimensions
        if (currentWidth != targetWidth || currentHeight != targetHeight) {
            result = scaleImage(result, targetWidth, targetHeight);
        }
        
        return result;
    }
    
    /**
     * Scale an image to specific dimensions using high quality settings.
     */
    private BufferedImage scaleImage(BufferedImage source, int width, int height) {
        // Create a new BufferedImage for the result
        BufferedImage result;
        
        // Preserve transparency for images with alpha channel
        if (source.getTransparency() != BufferedImage.OPAQUE) {
            result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        } else {
            result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        }
        
        // Set up the rendering process with maximum quality settings
        Graphics2D g2d = result.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_COLOR_RENDERING, RenderingHints.VALUE_COLOR_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_DITHERING, RenderingHints.VALUE_DITHER_ENABLE);
        g2d.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        
        // Draw the scaled image
        g2d.drawImage(source, 0, 0, width, height, null);
        g2d.dispose();
        
        return result;
    }
    
    /**
     * Apply a sharpening filter to enhance image clarity
     */
    private BufferedImage sharpenImage(BufferedImage image) {
        float[] sharpenMatrix = {
            0, -0.2f, 0,
            -0.2f, 1.8f, -0.2f,
            0, -0.2f, 0
        };
        
        java.awt.image.Kernel kernel = new java.awt.image.Kernel(3, 3, sharpenMatrix);
        java.awt.image.ConvolveOp convolveOp = new java.awt.image.ConvolveOp(
            kernel, java.awt.image.ConvolveOp.EDGE_NO_OP, null);
        
        int imageType = image.getTransparency() != BufferedImage.OPAQUE
                ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        if (image.getType() != imageType) {
            BufferedImage normalized = new BufferedImage(image.getWidth(), image.getHeight(), imageType);
            Graphics2D graphics = normalized.createGraphics();
            try {
                graphics.drawImage(image, 0, 0, null);
            } finally {
                graphics.dispose();
            }
            image = normalized;
        }
        BufferedImage output = new BufferedImage(image.getWidth(), image.getHeight(), imageType);
        
        // Apply the filter
        return convolveOp.filter(image, output);
    }
}
