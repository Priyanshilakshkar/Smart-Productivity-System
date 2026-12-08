package com.example.productivity;

import com.example.productivity.Entities.Progress;
import com.example.productivity.repository.ProgressAttachments;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Service
public class ProgressFileStorageService {
    private final ProgressAttachments attachments;
    private final Path uploadDirectory;

    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "docx", "zip");

    public ProgressFileStorageService(
            ProgressAttachments attachments,
            @Value("${app.file.upload-dir}") String uploadDir
    ) {
        this.attachments = attachments;
        this.uploadDirectory = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();

        try {
            Files.createDirectories(uploadDirectory);
        } catch (IOException e) {
            throw new RuntimeException(
                    "Could not create upload directory", e
            );
        }
    }

    public ProgressAttachment store(
            MultipartFile file,
            Progress progress
    ) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Maximum file size is 20 MB"
            );
        }

        String originalName = Paths.get(
                Objects.requireNonNull(file.getOriginalFilename())
        ).getFileName().toString();

        String extension = getExtension(originalName);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Only PDF, DOCX and ZIP files are allowed"
            );
        }

        String storedName = UUID.randomUUID() + "." + extension;

        Path destination = uploadDirectory.resolve(storedName)
                .normalize();

        if (!destination.startsWith(uploadDirectory)) {
            throw new SecurityException("Invalid file path");
        }

        Files.copy(file.getInputStream(), destination);

        ProgressAttachment attachment = new ProgressAttachment();
        attachment.setProgress(progress);
        attachment.setOriginalFilename(originalName);
        attachment.setStoredFilename(storedName);
        attachment.setContentType(file.getContentType());
        attachment.setFileSize(file.getSize());
        attachment.setStoragePath(destination.toString());

        return attachments.save(attachment);
    }

    public List<ProgressAttachment> storeAll(
            List<MultipartFile> files,
            Progress progress
    ) throws IOException {

        List<ProgressAttachment> saved = new ArrayList<>();

        if (files == null) {
            return saved;
        }

        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                saved.add(store(file, progress));
            }
        }

        return saved;
    }

    private String getExtension(String filename) {
        int index = filename.lastIndexOf('.');
        if (index < 0) {
            return "";
        }
        return filename.substring(index + 1).toLowerCase(Locale.ROOT);
    }
    public List<ProgressAttachment> getAttachments(Long progressId) {
        return attachments.findByProgress_Id(progressId);
    }

    public Path getFilePath(ProgressAttachment attachment) {
        Path filePath = Paths.get(attachment.getStoragePath())
                .toAbsolutePath()
                .normalize();

        if (!filePath.startsWith(uploadDirectory)) {
            throw new SecurityException("Invalid file path");
        }

        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new IllegalArgumentException("Attachment file not found");
        }

        return filePath;
    }
    public ProgressAttachment getAttachmentById(Long attachmentId) {
        return attachments.findById(attachmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Attachment not found"));
    }
}
