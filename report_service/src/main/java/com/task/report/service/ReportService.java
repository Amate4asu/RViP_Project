package com.task.report.service;

import com.task.report.dto.VisitorReportDto;
import com.task.report.entity.Visitor;
import com.task.report.repository.VisitorRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReportService {

    private final VisitorRepository visitorRepository;

    public ReportService(VisitorRepository visitorRepository) {
        this.visitorRepository = visitorRepository;
    }

    public List<VisitorReportDto> getVisitorsReport() {

        List<Visitor> visitors =
                visitorRepository.findAllByOrderByIdAsc();

        return visitors.stream()
                .map(this::convertToDto)
                .toList();
    }

    private VisitorReportDto convertToDto(Visitor visitor) {

        return new VisitorReportDto(
                visitor.getId(),
                visitor.getLastName(),
                visitor.getFirstName(),
                visitor.getMiddleName(),
                visitor.getPhone(),
                visitor.getEmail(),
                visitor.getRegisteredAt(),
                visitor.getTerminatedAt(),
                visitor.isHasDisk(),
                visitor.isActive()
        );
    }

    public long getTotalVisitors() {
        return visitorRepository.count();
    }

    public long getVisitorsWithDisks() {
        return visitorRepository.findAll()
                .stream()
                .filter(Visitor::isHasDisk)
                .count();
    }
}