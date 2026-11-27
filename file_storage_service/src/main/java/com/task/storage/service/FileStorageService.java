package com.task.storage.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Service
public class FileStorageService {

    private final Path storageDirectory;

    public FileStorageService(
            @Value("${file.storage.directory}") String storageDirectory
    ) {
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    public String saveCsvFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Загружаемый файл не должен быть пустым");
        }

        String originalFileName = file.getOriginalFilename();
        if (originalFileName == null || !originalFileName.toLowerCase().endsWith(".csv")) {
            throw new IllegalArgumentException("Допускаются только файлы в формате CSV");
        }

        String fileName = Path.of(originalFileName).getFileName().toString();
        if (!fileName.matches("[A-Za-z0-9._-]+\\.csv")) {
            throw new IllegalArgumentException("Недопустимое имя файла");
        }

        try {
            Files.createDirectories(storageDirectory);
            Path target = storageDirectory.resolve(fileName).normalize();

            if (!target.startsWith(storageDirectory)) {
                throw new IllegalArgumentException("Недопустимый путь к файлу");
            }

            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return fileName;
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось сохранить загруженный файл", exception);
        }
    }
}