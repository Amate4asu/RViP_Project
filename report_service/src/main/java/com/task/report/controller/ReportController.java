package com.task.report.controller;

import com.task.report.dto.VisitorReportDto;
import com.task.report.service.ReportService;
import com.task.report.dto.FileStorageResponse;
import com.task.report.service.CsvReportService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;
    private final CsvReportService csvReportService;

    public ReportController(
            ReportService reportService,
            CsvReportService csvReportService
    ) {
        this.reportService = reportService;
        this.csvReportService = csvReportService;
    }

    @GetMapping("/visitors")
    public List<VisitorReportDto> getVisitorsReport() {
        return reportService.getVisitorsReport();
    }

    @GetMapping("/visitors/summary")
    public VisitorSummaryDto getVisitorsSummary() {
        return new VisitorSummaryDto(
                reportService.getTotalVisitors(),
                reportService.getVisitorsWithDisks()
        );
    }

    @PostMapping("/visitors/export")
    public FileStorageResponse exportVisitorsReport() {
        return csvReportService.generateAndSaveVisitorsReport();
    }

    public record VisitorSummaryDto(
            long totalVisitors,
            long visitorsWithDisks
    ) {
    }
}