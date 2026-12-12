package com.resolveiq.controller;

import com.resolveiq.dto.CreateTicketRequest;
import com.resolveiq.dto.AssignTicketRequest;
import com.resolveiq.dto.UpdateTicketStatusRequest;
import com.resolveiq.dto.TicketDetailsResponse;

import com.resolveiq.enums.Priority;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.enums.SlaStatus;

import com.resolveiq.model.TicketHistory;

import com.resolveiq.service.TicketService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;


    // Constructor dependency injection

    public TicketController(
            TicketService ticketService) {

        this.ticketService = ticketService;
    }


    // ==========================================
    // 1. RETRIEVE AND FILTER TICKETS
    // ==========================================

    @GetMapping
    public ResponseEntity<List<TicketDetailsResponse>> getTickets(

            @RequestParam(
                    name = "keyword",
                    required = false
            ) String keyword,

            @RequestParam(
                    name = "status",
                    required = false
            ) TicketStatus status,

            @RequestParam(
                    name = "priority",
                    required = false
            ) Priority priority,

            @RequestParam(
                    name = "categoryId",
                    required = false
            ) Integer categoryId,

            @RequestParam(
                    name = "technicianId",
                    required = false
            ) Integer technicianId,

            @RequestParam(
                    name = "slaStatus",
                    required = false
            ) SlaStatus slaStatus) {

        List<TicketDetailsResponse> tickets =
                ticketService.searchTickets(
                        keyword,
                        status,
                        priority,
                        categoryId,
                        technicianId,
                        slaStatus
                );

        return ResponseEntity.ok(tickets);
    }


    // ==========================================
    // 2. RETRIEVE TICKET BY ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<TicketDetailsResponse> getTicketById(
            @PathVariable("id") Long ticketId) {

        TicketDetailsResponse ticket =
                ticketService.getTicketById(ticketId);

        return ResponseEntity.ok(ticket);
    }


    // ==========================================
    // 3. CREATE NEW TICKET
    // ==========================================

    @PostMapping
    public ResponseEntity<TicketDetailsResponse> createTicket(
            @Valid @RequestBody CreateTicketRequest request) {

        TicketDetailsResponse createdTicket =
                ticketService.createTicket(request);

        URI location = URI.create(
                "/api/tickets/" + createdTicket.ticketId()
        );

        return ResponseEntity
                .created(location)
                .body(createdTicket);
    }


    // ==========================================
    // 4. ASSIGN TECHNICIAN
    // ==========================================

    @PatchMapping("/{id}/assign")
    public ResponseEntity<TicketDetailsResponse> assignTicket(

            @PathVariable("id") Long ticketId,

            @Valid @RequestBody AssignTicketRequest request) {

        TicketDetailsResponse updatedTicket =
                ticketService.assignTicket(
                        ticketId,
                        request
                );

        return ResponseEntity.ok(updatedTicket);
    }


    // ==========================================
    // 5. UPDATE TICKET STATUS
    // ==========================================

    @PatchMapping("/{id}/status")
    public ResponseEntity<TicketDetailsResponse> updateTicketStatus(

            @PathVariable("id") Long ticketId,

            @Valid @RequestBody UpdateTicketStatusRequest request) {

        TicketDetailsResponse updatedTicket =
                ticketService.updateTicketStatus(
                        ticketId,
                        request
                );

        return ResponseEntity.ok(updatedTicket);
    }


    // ==========================================
    // 6. RETRIEVE TICKET HISTORY
    // ==========================================

    @GetMapping("/{id}/history")
    public ResponseEntity<List<TicketHistory>> getTicketHistory(
            @PathVariable("id") Long ticketId) {

        List<TicketHistory> history =
                ticketService.getTicketHistory(ticketId);

        return ResponseEntity.ok(history);
    }
}