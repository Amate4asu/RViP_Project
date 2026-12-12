package com.task.rental.client;

import com.task.rental.dto.VisitorReportDto;
import com.task.rental.dto.VisitorSummaryDto;
import com.task.rental.dto.FileStorageResponse;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Component
public class ReportClient {

    private final RestTemplate restTemplate;
    private final String reportServiceUrl;
    private final String fileStorageServiceUrl;
    private final Executor fileStorageExecutor;

    public ReportClient(
            RestTemplate restTemplate,
            @Value("${report.service.url}") String reportServiceUrl,
            @Value("${file.storage.service.url}") String fileStorageServiceUrl,
            @Qualifier("fileStorageExecutor") Executor fileStorageExecutor
    ) {
        this.restTemplate = restTemplate;
        this.reportServiceUrl = reportServiceUrl;
        this.fileStorageServiceUrl = fileStorageServiceUrl;
        this.fileStorageExecutor = fileStorageExecutor;
    }

    public List<VisitorReportDto> getVisitorsReport() {
        return restTemplate.exchange(
                reportServiceUrl + "/api/v1/reports/visitors",
                org.springframework.http.HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<VisitorReportDto>>() {}
        ).getBody();
    }

    public VisitorSummaryDto getVisitorsSummary() {
        return restTemplate.getForObject(
                reportServiceUrl + "/api/v1/reports/visitors/summary",
                VisitorSummaryDto.class
        );
    }

    public FileStorageResponse exportVisitorsReport() {
        return restTemplate.postForObject(
                reportServiceUrl + "/api/v1/reports/visitors/export",
                null,
                FileStorageResponse.class
        );
    }

    public CompletableFuture<byte[]> downloadReport(String fileName) {

        return CompletableFuture.supplyAsync(() -> {

            String encodedFileName = UriUtils.encodePathSegment(
                    fileName,
                    StandardCharsets.UTF_8
            );

            String url = fileStorageServiceUrl
                    + "/api/v1/files/download/"
                    + encodedFileName;

            return restTemplate.getForObject(
                    url,
                    byte[].class
            );

        }, fileStorageExecutor);
    }
}