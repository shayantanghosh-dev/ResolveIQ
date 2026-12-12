package com.resolveiq.dto;

import com.resolveiq.enums.Priority;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.enums.SlaStatus;

import java.time.LocalDateTime;

public record TicketDetailsResponse(

    Long ticketId,
    String title,
    String description,

    Integer employeeId,
    String employeeName,
    String department,

    Integer technicianId,
    String technicianName,

    Integer categoryId,
    String categoryName,

    Integer slaPolicyId,
    Priority priority,

    TicketStatus status,

    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    LocalDateTime slaDeadline,
    LocalDateTime resolvedAt,
    LocalDateTime closedAt,

    SlaStatus slaStatus

) {
}