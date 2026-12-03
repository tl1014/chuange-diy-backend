package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.service.validator.MediaValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1101;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1102;

@Service
public class MediaStorageService {

    private final Path rootUploadDir;

    public MediaStorageService(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.rootUploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storeImage(MultipartFile file, String folder) {
        String contentType = MediaValidator.validateAndGetContentType(file);

        byte[] content;
        try {
            content = file.getBytes();
        } catch (Exception e) {
            throw new ServiceExceptionResponse(ERROR1101, 400, "Failed to read uploaded image");
        }

        MediaValidator.validateImageBytes(content, contentType);

        String ext = switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };

        String safeSubFolder = (folder == null || folder.isBlank())
                ? "misc"
                : folder.replaceAll("[^A-Za-z0-9_-]", "");
        if (safeSubFolder.isBlank()) {
            safeSubFolder = "misc";
        }

        Path targetDir = rootUploadDir.resolve(safeSubFolder).normalize();
        if (!targetDir.startsWith(rootUploadDir)) {
            throw new ServiceExceptionResponse(ERROR1101, 400, "Invalid storage path");
        }

        String fileName = UUID.randomUUID() + ext;
        Path targetFile = targetDir.resolve(fileName).normalize();
        try {
            Files.createDirectories(targetDir);
            Files.write(targetFile, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (Exception e) {
            throw new ServiceExceptionResponse(ERROR1102, 500);
        }

        return "/uploads/" + safeSubFolder + "/" + fileName;
    }
}