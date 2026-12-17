package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.service.validator.MediaValidator;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.UUID;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1101;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1102;

@Service
public class MediaStorageService {

    private static final Logger logger = LoggerFactory.getLogger(MediaStorageService.class);

    private final String storageMode;
    private final Path rootUploadDir;
    private final String s3Bucket;
    private final String s3PublicBaseUrl;
    private final S3Client s3Client;

    public MediaStorageService(
            @Value("${app.storage.mode:local}") String storageMode,
            @Value("${app.upload-dir:uploads}") String uploadDir,
            @Value("${app.storage.s3.endpoint:}") String s3Endpoint,
            @Value("${app.storage.s3.region:auto}") String s3Region,
            @Value("${app.storage.s3.bucket:}") String s3Bucket,
            @Value("${app.storage.s3.access-key:}") String s3AccessKey,
            @Value("${app.storage.s3.secret-key:}") String s3SecretKey,
            @Value("${app.storage.s3.public-base-url:}") String s3PublicBaseUrl) {
        this.storageMode = storageMode == null ? "local" : storageMode.trim().toLowerCase(Locale.ROOT);
        this.rootUploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.s3Bucket = s3Bucket == null ? "" : s3Bucket.trim();
        this.s3PublicBaseUrl = s3PublicBaseUrl == null ? "" : s3PublicBaseUrl.trim().replaceAll("/+$", "");

        if ("s3".equals(this.storageMode)) {
            if (this.s3Bucket.isBlank() || s3AccessKey == null || s3AccessKey.isBlank()
                    || s3SecretKey == null || s3SecretKey.isBlank()) {
                throw new IllegalStateException("S3/R2 storage mode requires bucket, access-key, and secret-key");
            }
            var builder = S3Client.builder()
                    .region(Region.of((s3Region == null || s3Region.isBlank()) ? "auto" : s3Region.trim()))
                    .credentialsProvider(StaticCredentialsProvider.create(
                            AwsBasicCredentials.create(s3AccessKey.trim(), s3SecretKey.trim())
                    ))
                    .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
            if (s3Endpoint != null && !s3Endpoint.isBlank()) {
                builder.endpointOverride(URI.create(s3Endpoint.trim()));
            }
            this.s3Client = builder.build();
            logger.info("Initialized S3/R2 MediaStorageService (bucket={}, publicBaseUrl={})", this.s3Bucket, this.s3PublicBaseUrl);
        } else {
            this.s3Client = null;
            logger.info("Initialized local MediaStorageService (rootUploadDir={})", this.rootUploadDir);
        }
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

        String fileName = UUID.randomUUID() + ext;

        if ("s3".equals(storageMode) && s3Client != null) {
            String key = safeSubFolder + "/" + fileName;
            try {
                PutObjectRequest putReq = PutObjectRequest.builder()
                        .bucket(s3Bucket)
                        .key(key)
                        .contentType(contentType)
                        .cacheControl("public, max-age=31536000, immutable")
                        .build();
                s3Client.putObject(putReq, RequestBody.fromBytes(content));
                return s3PublicBaseUrl.isBlank() ? "/" + key : s3PublicBaseUrl + "/" + key;
            } catch (Exception e) {
                logger.error("Failed to upload image to S3/R2 key={}", key, e);
                throw new ServiceExceptionResponse(ERROR1102, 500);
            }
        }

        Path targetDir = rootUploadDir.resolve(safeSubFolder).normalize();
        if (!targetDir.startsWith(rootUploadDir)) {
            throw new ServiceExceptionResponse(ERROR1101, 400, "Invalid storage path");
        }

        Path targetFile = targetDir.resolve(fileName).normalize();
        try {
            Files.createDirectories(targetDir);
            Files.write(targetFile, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (Exception e) {
            throw new ServiceExceptionResponse(ERROR1102, 500);
        }

        return "/uploads/" + safeSubFolder + "/" + fileName;
    }

    @PreDestroy
    public void shutdown() {
        if (s3Client != null) {
            s3Client.close();
        }
    }
}
