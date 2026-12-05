package com.task.report.service;

import com.task.report.dto.FileStorageResponse;
import com.task.report.dto.VisitorReportDto;
import com.task.report.entity.OutboxMessage;
import com.task.report.entity.ReportSaga;
import com.task.report.repository.OutboxRepository;
import com.task.report.repository.ReportSagaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class CsvReportService {

    private final ReportService reportService;
    private final OutboxRepository outboxRepository;
    private final ReportSagaRepository sagaRepository;

    private static final DateTimeFormatter FILE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    public CsvReportService(
            ReportService reportService,
            OutboxRepository outboxRepository,
            ReportSagaRepository sagaRepository
    ) {
        this.reportService = reportService;
        this.outboxRepository = outboxRepository;
        this.sagaRepository = sagaRepository;
    }

    @Transactional
    public FileStorageResponse generateAndSaveVisitorsReport() {

        List<VisitorReportDto> visitors =
                reportService.getVisitorsReport();

        String csvContent = convertToCsv(visitors);

        String fileName = "visitors_report_" +
                LocalDateTime.now().format(FILE_DATE_FORMAT) +
                ".csv";

        byte[] fileContent =
                csvContent.getBytes(StandardCharsets.UTF_8);

        ReportSaga saga = new ReportSaga(fileName);
        saga.markUploadRequested();

        sagaRepository.save(saga);

        OutboxMessage outbox = new OutboxMessage(
                fileName,
                "text/csv",
                fileContent,
                saga.getId()
        );

        outboxRepository.save(outbox);

        return new FileStorageResponse(
                fileName,
                "Отчёт создан и поставлен в очередь на сохранение"
        );
    }

    private String convertToCsv(List<VisitorReportDto> visitors) {

        StringBuilder csv = new StringBuilder();

        csv.append('\uFEFF');

        csv.append("id,lastName,firstName,middleName,phone,email,")
                .append("registeredAt,terminatedAt,hasDisk,active\n");

        for (VisitorReportDto visitor : visitors) {

            csv.append(visitor.id()).append(",");
            csv.append(escapeCsv(visitor.lastName())).append(",");
            csv.append(escapeCsv(visitor.firstName())).append(",");
            csv.append(escapeCsv(visitor.middleName())).append(",");
            csv.append(escapeCsv(visitor.phone())).append(",");
            csv.append(escapeCsv(visitor.email())).append(",");
            csv.append(escapeCsv(visitor.registeredAt())).append(",");
            csv.append(escapeCsv(visitor.terminatedAt())).append(",");
            csv.append(visitor.hasDisk()).append(",");
            csv.append(visitor.active()).append("\n");
        }

        return csv.toString();
    }

    private String escapeCsv(Object value) {

        if (value == null) {
            return "\"\"";
        }

        String escaped = value.toString().replace("\"", "\"\"");

        return "\"" + escaped + "\"";
    }
}
