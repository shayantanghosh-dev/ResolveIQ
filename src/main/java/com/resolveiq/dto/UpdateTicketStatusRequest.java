package com.resolveiq.dto;

import com.resolveiq.enums.TicketStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTicketStatusRequest(

    @NotNull(message = "Ticket status is required")
    TicketStatus status,

    @Size(max = 500,
          message = "Remarks cannot exceed 500 characters")
    String remarks

) {
}