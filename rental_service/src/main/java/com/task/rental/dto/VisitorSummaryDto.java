package com.task.rental.dto;

public record VisitorSummaryDto(
        long totalVisitors,
        long visitorsWithDisks
) {
}