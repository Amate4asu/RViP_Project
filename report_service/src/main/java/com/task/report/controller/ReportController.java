package com.task.report.controller;

import com.task.report.dto.VisitorReportDto;
import com.task.report.service.ReportService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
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

    public record VisitorSummaryDto(
            long totalVisitors,
            long visitorsWithDisks
    ) {
    }
}