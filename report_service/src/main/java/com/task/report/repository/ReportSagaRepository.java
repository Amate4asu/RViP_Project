package com.task.report.repository;

import com.task.report.entity.ReportSaga;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReportSagaRepository
        extends JpaRepository<ReportSaga, UUID> {
}