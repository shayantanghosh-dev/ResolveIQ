package com.resolveiq.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AssignTicketRequest(

    @NotNull(message = "Technician ID is required")
    @Positive(message = "Invalid technician ID")
    Integer technicianId

) {
}