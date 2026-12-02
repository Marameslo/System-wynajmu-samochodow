package com.example.demo.servise;

import com.example.demo.config.UploadDirectory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageStorageService {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final Path root;

    public ImageStorageService(@Value("${app.upload-dir}") String uploadDir) throws IOException {
        this.root = UploadDirectory.resolve(uploadDir);
        Files.createDirectories(root.resolve("vehicles"));
    }

    // Store an uploaded image file and return its URL
    public String store(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }
        String original = file.getOriginalFilename();
        String ext = (original != null && original.contains("."))
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase()
                : "";
        if (!ALLOWED_EXT.contains(ext) || !ALLOWED_TYPES.contains(file.getContentType())) {
            throw new IllegalArgumentException("Only JPG, PNG or WEBP images are allowed");
        }

        String fileName = UUID.randomUUID() + "." + ext;
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve("vehicles").resolve(fileName));
        }
        return "/images/vehicles/" + fileName;
    }

    // Delete an image file by its URL
    public void delete(String url) {
        if (url == null || !url.startsWith("/images/")) return;
        try {
            Path p = root.resolve(url.substring("/images/".length())).normalize();
            if (p.startsWith(root)) {
                Files.deleteIfExists(p);
            }
        } catch (IOException ignored) {
        }
    }
}