package com.chuange.diy.backend.service.validator;

import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Locale;
import java.util.Set;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1101;

public class MediaValidator {

    public static final long MAX_BYTES = 8L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif"
    );

    public static String validateAndGetContentType(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ServiceExceptionResponse(ERROR1101, 400, "Image file is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ServiceExceptionResponse(ERROR1101, 400, "Image file exceeds 8MB limit");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ServiceExceptionResponse(ERROR1101, 400, "Only JPG, PNG, WEBP, GIF images are supported");
        }
        return contentType;
    }

    public static void validateImageBytes(byte[] content, String contentType) {
        if (content == null || content.length == 0 || content.length > MAX_BYTES) {
            throw new ServiceExceptionResponse(ERROR1101, 400, "Invalid image size");
        }
        if (!"image/webp".equals(contentType)) {
            try (ByteArrayInputStream bais = new ByteArrayInputStream(content)) {
                BufferedImage img = ImageIO.read(bais);
                if (img == null) {
                    throw new ServiceExceptionResponse(ERROR1101, 400, "Corrupted or unsupported image content");
                }
            } catch (ServiceExceptionResponse e) {
                throw e;
            } catch (Exception e) {
                throw new ServiceExceptionResponse(ERROR1101, 400, "Failed to parse image content");
            }
        }
    }

    private MediaValidator() {
    }
}
