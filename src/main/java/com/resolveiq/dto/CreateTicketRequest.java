package com.resolveiq.dto;

import com.resolveiq.enums.Priority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(

    @NotBlank(message = "Ticket title is required")
    @Size(max = 200,
          message = "Title cannot exceed 200 characters")
    String title,

    @NotBlank(message = "Description is required")
    @Size(max = 5000,
          message = "Description cannot exceed 5000 characters")
    String description,

    @NotNull(message = "Employee ID is required")
    @Positive(message = "Invalid employee ID")
    Integer employeeId,

    @NotNull(message = "Category ID is required")
    @Positive(message = "Invalid category ID")
    Integer categoryId,

    @NotNull(message = "Priority is required")
    Priority priority

) {
}