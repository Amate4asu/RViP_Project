package com.task.rental.client;

import com.task.rental.dto.VisitorReportDto;
import com.task.rental.dto.VisitorSummaryDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import com.task.rental.dto.FileStorageResponse;

import java.util.List;

@Component
public class ReportClient {

    private final RestTemplate restTemplate;
    private final String reportServiceUrl;

    public ReportClient(
            RestTemplate restTemplate,
            @Value("${report.service.url}") String reportServiceUrl
    ) {
        this.restTemplate = restTemplate;
        this.reportServiceUrl = reportServiceUrl;
    }

    public List<VisitorReportDto> getVisitorsReport() {
        return restTemplate.exchange(
                reportServiceUrl + "/api/v1/reports/visitors",
                HttpMethod.GET,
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
}