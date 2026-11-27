package com.task.rental.controller;

import com.task.rental.client.ReportClient;
import com.task.rental.dto.VisitorReportDto;
import com.task.rental.dto.VisitorSummaryDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.task.rental.dto.FileStorageResponse;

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
}