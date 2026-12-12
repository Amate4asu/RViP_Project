
package com.task.storage.controller;

import com.task.storage.dto.FileStorageResponse;
import com.task.storage.service.ObjectService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.FileSystemResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {

    private final ObjectService objectService;
    private final String reportsBucket;

    public FileController(
            ObjectService objectService,
            @Value("${file.storage.reports-bucket:reports}") String reportsBucket
    ) {
        this.objectService = objectService;
        this.reportsBucket = reportsBucket;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FileStorageResponse uploadCsvFile(
            @RequestParam("file") MultipartFile file
    ) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Загружаемый файл не должен быть пустым"
            );
        }

        String originalFileName = file.getOriginalFilename();

        if (originalFileName == null
                || !originalFileName.toLowerCase().endsWith(".csv")) {
            throw new IllegalArgumentException(
                    "Допускаются только файлы в формате CSV"
            );
        }

        String fileName = originalFileName
                .replace("\\", "/");

        fileName = fileName.substring(fileName.lastIndexOf('/') + 1);

        if (!fileName.matches("[A-Za-z0-9._-]+\\.csv")) {
            throw new IllegalArgumentException(
                    "Недопустимое имя файла"
            );
        }

        objectService.upload(
                reportsBucket,
                fileName,
                file.getInputStream(),
                file.getContentType()
        );

        return new FileStorageResponse(
                fileName,
                "Отчёт успешно сохранён"
        );
    }

    @GetMapping("/download/{fileName:.+}")
    public ResponseEntity<byte[]> downloadCsvFile(
            @PathVariable String fileName
    ) throws IOException {

        if (!fileName.matches("[A-Za-z0-9._-]+\\.csv")) {
            throw new IllegalArgumentException(
                    "Недопустимое имя файла"
            );
        }

        Path filePath = objectService.getFilePath(
                reportsBucket,
                fileName
        );

        byte[] fileContent = Files.readAllBytes(filePath);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .contentLength(fileContent.length)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(fileName)
                                .build()
                                .toString()
                )
                .body(fileContent);
    }
}
