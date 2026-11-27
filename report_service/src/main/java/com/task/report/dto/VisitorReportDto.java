package com.task.report.dto;

import java.time.LocalDateTime;

public record VisitorReportDto(
        Long id,
        String lastName,
        String firstName,
        String middleName,
        String phone,
        String email,
        LocalDateTime registeredAt,
        LocalDateTime terminatedAt,
        boolean hasDisk,
        boolean active

) {
}