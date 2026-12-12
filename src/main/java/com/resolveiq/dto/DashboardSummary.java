package com.resolveiq.dto;

public record DashboardSummary(

    long totalTickets,
    long activeTickets,
    long completedTickets,
    long overdueTickets,
    Double averageResolutionHours,
    Double slaComplianceRate

) {
}