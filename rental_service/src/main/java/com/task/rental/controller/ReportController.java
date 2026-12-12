package com.task.rental.controller;

import com.task.rental.client.ReportClient;
import com.task.rental.dto.VisitorReportDto;
import com.task.rental.dto.VisitorSummaryDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.task.rental.dto.FileStorageResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.concurrent.CompletableFuture;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportClient reportClient;

    public ReportController(ReportClient reportClient) {
        this.reportClient = reportClient;
    }

    @GetMapping("/visitors")
    public List<VisitorReportDto> getVisitorsReport() {
        return reportClient.getVisitorsReport();
    }

    @GetMapping("/visitors/summary")
    public VisitorSummaryDto getVisitorsSummary() {
        return reportClient.getVisitorsSummary();
    }

    @PostMapping("/visitors/export")
    public FileStorageResponse exportVisitorsReport() {
        return reportClient.exportVisitorsReport();
    }

    @GetMapping("/files/{fileName:.+}")
    public CompletableFuture<ResponseEntity<byte[]>> downloadReport(
            @PathVariable String fileName
    ) {

        if (!fileName.matches("[A-Za-z0-9._-]+\\.csv")) {
            throw new IllegalArgumentException(
                    "Недопустимое имя файла"
            );
        }

        return reportClient.downloadReport(fileName)
                .thenApply(fileContent -> {

                    if (fileContent == null) {
                        throw new IllegalStateException(
                                "Файловое хранилище вернуло пустой ответ"
                        );
                    }

                    return ResponseEntity.ok()
                            .contentType(
                                    MediaType.parseMediaType("text/csv")
                            )
                            .header(
                                    HttpHeaders.CONTENT_DISPOSITION,
                                    "attachment; filename=\"" + fileName + "\""
                            )
                            .body(fileContent);
                });
    }
}