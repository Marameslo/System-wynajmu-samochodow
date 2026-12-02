package com.example.demo.config;

import java.nio.file.Files;
import java.nio.file.Path;

public final class UploadDirectory {

    private UploadDirectory() {
    }

//metoda do rozwiązywania ścieżki katalogu przesyłania plików, uwzględniająca zarówno ścieżki bezwzględne, jak i względne.
    public static Path resolve(String configuredPath) {
        Path configured = Path.of(configuredPath);
        if (configured.isAbsolute()) {
            return configured.normalize();
        }

        Path workingDirectory = Path.of("").toAbsolutePath().normalize();
        Path backendDirectory = workingDirectory.resolve("Backend").resolve(configured).normalize();
        if (Files.isDirectory(backendDirectory)) {
            return backendDirectory;
        }
        return workingDirectory.resolve(configured).normalize();
    }
}
