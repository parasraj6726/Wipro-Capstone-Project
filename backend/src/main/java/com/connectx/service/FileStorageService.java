package com.connectx.service;

import com.connectx.dto.response.FileUploadResponse;
import com.connectx.enums.MessageType;
import com.connectx.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> BLOCKED_EXTENSIONS = Set.of(
        "exe", "bat", "cmd", "sh", "ps1", "msi", "dll", "vbs", "js"
    );

    private final Path uploadLocation;

    public FileStorageService(@Value("${app.storage.upload-dir:uploads}") String uploadDir) {
        this.uploadLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadLocation);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload directory", ex);
        }
    }

    public FileUploadResponse storeFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File must not be empty");
        }

        String originalName = StringUtils.cleanPath(
            file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment"
        );
        if (originalName.contains("..")) {
            throw new BadRequestException("Invalid filename path sequence");
        }

        String extension = extractExtension(originalName);
        if (BLOCKED_EXTENSIONS.contains(extension.toLowerCase())) {
            throw new BadRequestException("This file type is not allowed for security reasons");
        }

        String storedFileName = UUID.randomUUID() + (extension.isEmpty() ? "" : "." + extension);
        Path targetPath = this.uploadLocation.resolve(storedFileName).normalize();
        if (!targetPath.startsWith(this.uploadLocation)) {
            throw new BadRequestException("Invalid target file path");
        }

        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file", ex);
        }

        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        MessageType messageType = contentType.startsWith("image/") ? MessageType.IMAGE : MessageType.FILE;

        return new FileUploadResponse(
            "/uploads/" + storedFileName,
            originalName,
            file.getSize(),
            contentType,
            messageType
        );
    }

    private String extractExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot < 0 || lastDot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(lastDot + 1);
    }
}
