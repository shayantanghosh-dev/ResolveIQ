package com.resolveiq.service;

import com.resolveiq.dto.CreateTicketRequest;
import com.resolveiq.dto.AssignTicketRequest;
import com.resolveiq.dto.UpdateTicketStatusRequest;
import com.resolveiq.dto.TicketDetailsResponse;

import com.resolveiq.enums.Priority;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.enums.SlaStatus;

import com.resolveiq.model.Ticket;
import com.resolveiq.model.TicketHistory;
import com.resolveiq.model.Technician;
import com.resolveiq.model.SlaPolicy;

import com.resolveiq.repository.EmployeeRepository;
import com.resolveiq.repository.TechnicianRepository;
import com.resolveiq.repository.CategoryRepository;
import com.resolveiq.repository.SlaPolicyRepository;
import com.resolveiq.repository.TicketRepository;
import com.resolveiq.repository.TicketHistoryRepository;

import com.resolveiq.exception.ResourceNotFoundException;
import com.resolveiq.exception.BusinessRuleException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Validated
@Transactional(readOnly = true)
public class TicketService {
    private com.resolveiq.security.Account actor(){return com.resolveiq.security.Account.current();}
    private boolean visible(TicketDetailsResponse t){return actor()==null || actor().owns(t.employeeId(),t.technicianId());}
    private void allow(boolean b){com.resolveiq.security.Account.require(b);}

    private final EmployeeRepository employeeRepository;

    private final TechnicianRepository technicianRepository;

    private final CategoryRepository categoryRepository;

    private final SlaPolicyRepository slaPolicyRepository;

    private final TicketRepository ticketRepository;

    private final TicketHistoryRepository ticketHistoryRepository;


    // ==========================================
    // 1. CONSTRUCTOR DEPENDENCY INJECTION
    // ==========================================

    public TicketService(
            EmployeeRepository employeeRepository,
            TechnicianRepository technicianRepository,
            CategoryRepository categoryRepository,
            SlaPolicyRepository slaPolicyRepository,
            TicketRepository ticketRepository,
            TicketHistoryRepository ticketHistoryRepository) {

        this.employeeRepository = employeeRepository;

        this.technicianRepository = technicianRepository;

        this.categoryRepository = categoryRepository;

        this.slaPolicyRepository = slaPolicyRepository;

        this.ticketRepository = ticketRepository;

        this.ticketHistoryRepository =
                ticketHistoryRepository;
    }


    // ==========================================
    // 2. RETRIEVE ALL TICKETS
    // ==========================================

    public List<TicketDetailsResponse> getAllTickets() {

        return ticketRepository.findAll().stream().filter(this::visible).toList();
    }


    // ==========================================
    // 3. RETRIEVE TICKET BY ID
    // ==========================================

    public TicketDetailsResponse getTicketById(
            Long ticketId) {

        return ticketRepository
                .findDetailsById(ticketId)
                .filter(this::visible)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Ticket not found with ID: "
                                + ticketId
                        )
                );
    }


    // ==========================================
    // 4. SEARCH AND FILTER TICKETS
    // ==========================================

    public List<TicketDetailsResponse> searchTickets(
            String keyword,
            TicketStatus status,
            Priority priority,
            Integer categoryId,
            Integer technicianId,
            SlaStatus slaStatus) {

        return ticketRepository.search(
                keyword,
                status,
                priority,
                categoryId,
                technicianId,
                slaStatus
        ).stream().filter(this::visible).toList();
    }


    // ==========================================
    // 5. RETRIEVE TICKET HISTORY
    // ==========================================

    public List<TicketHistory> getTicketHistory(
            Long ticketId) {

        getTicketById(ticketId);
        ticketRepository.findById(ticketId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Ticket not found with ID: "
                                + ticketId
                        )
                );

        return ticketHistoryRepository
                .findByTicketId(ticketId);
    }


    // ==========================================
    // 6. CREATE NEW TICKET
    // ==========================================

    @Transactional
    public TicketDetailsResponse createTicket(
            @NotNull @Valid CreateTicketRequest request) {

        allow(actor()==null || actor().admin() || (actor().role().equals("EMPLOYEE") && java.util.Objects.equals(actor().employeeId(),request.employeeId())));
        if (actor()!=null && actor().username().startsWith("demo_") && ticketRepository.countForEmployee(actor().employeeId()) >= 10) {
            throw new BusinessRuleException("Demo workspaces support up to ten tickets");
        }
        // Validate employee

        if (!employeeRepository.existsById(
                request.employeeId())) {

            throw new ResourceNotFoundException(
                    "Employee not found with ID: "
                    + request.employeeId()
            );
        }


        // Validate category

        if (!categoryRepository.existsById(
                request.categoryId())) {

            throw new ResourceNotFoundException(
                    "Category not found with ID: "
                    + request.categoryId()
            );
        }


        // Retrieve SLA policy from MySQL

        SlaPolicy slaPolicy = slaPolicyRepository
                .findByPriority(request.priority())
                .orElseThrow(() ->
                        new BusinessRuleException(
                                "No SLA policy configured for priority: "
                                + request.priority()
                        )
                );


        // Validate SLA configuration

        if (slaPolicy.getResolutionHours() == null
                || slaPolicy.getResolutionHours() <= 0) {

            throw new BusinessRuleException(
                    "Invalid SLA resolution hours"
            );
        }


        // Generate creation timestamp

        LocalDateTime now =
                LocalDateTime.now().withNano(0);


        // Calculate SLA deadline

        LocalDateTime slaDeadline = now.plusHours(
                slaPolicy.getResolutionHours()
        );


        // Create Ticket object

        Ticket ticket = new Ticket();

        ticket.setTitle(
                request.title().trim()
        );

        ticket.setDescription(
                request.description().trim()
        );

        ticket.setEmployeeId(
                request.employeeId()
        );

        ticket.setCategoryId(
                request.categoryId()
        );

        ticket.setSlaPolicyId(
                slaPolicy.getSlaPolicyId()
        );

        ticket.setTechnicianId(null);

        ticket.setStatus(TicketStatus.OPEN);

        ticket.setCreatedAt(now);

        ticket.setUpdatedAt(now);

        ticket.setSlaDeadline(slaDeadline);

        ticket.setResolvedAt(null);

        ticket.setClosedAt(null);


        // Insert ticket into database

        Long ticketId =
                ticketRepository.save(ticket);


        // Automatically create audit history

        addHistory(
                ticketId,
                null,
                TicketStatus.OPEN,
                now,
                "Ticket created"
        );


        // Return complete ticket details

        return getTicketById(ticketId);
    }


    // ==========================================
    // 7. ASSIGN TECHNICIAN
    // ==========================================

    @Transactional
    public TicketDetailsResponse assignTicket(
            Long ticketId,
            @NotNull @Valid AssignTicketRequest request) {

        // Retrieve and lock ticket

        Ticket ticket =
                requireTicketForUpdate(ticketId);


        allow(actor()==null || actor().admin());
        // Only OPEN tickets can be assigned

        if (ticket.getStatus() != TicketStatus.OPEN) {

            throw new BusinessRuleException(
                    "Only OPEN tickets can be assigned"
            );
        }


        // Retrieve technician

        Technician technician = technicianRepository
                .findById(request.technicianId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Technician not found with ID: "
                                + request.technicianId()
                        )
                );


        // Validate technician availability

        if (!Boolean.TRUE.equals(
                technician.getIsActive())) {

            throw new BusinessRuleException(
                    "Cannot assign ticket to an inactive technician"
            );
        }


        LocalDateTime now =
                LocalDateTime.now().withNano(0);


        // Update ticket assignment and status

        int updatedRows =
                ticketRepository.assignTechnician(
                        ticketId,
                        technician.getTechnicianId(),
                        TicketStatus.ASSIGNED,
                        now
                );

        if (updatedRows != 1) {

            throw new IllegalStateException(
                    "Ticket assignment failed"
            );
        }


        // Create audit history

        addHistory(
                ticketId,
                TicketStatus.OPEN,
                TicketStatus.ASSIGNED,
                now,
                "Assigned to " + technician.getName()
        );


        return getTicketById(ticketId);
    }


    // ==========================================
    // 8. UPDATE TICKET STATUS
    // ==========================================

    @Transactional
    public TicketDetailsResponse updateTicketStatus(
            Long ticketId,
            @NotNull @Valid UpdateTicketStatusRequest request) {

        // Retrieve and lock ticket

        Ticket ticket =
                requireTicketForUpdate(ticketId);


        TicketStatus oldStatus =
                ticket.getStatus();

        TicketStatus newStatus =
                request.status();


        allow(actor()==null || (actor().owns(ticket.getEmployeeId(),ticket.getTechnicianId()) && (actor().admin() || (actor().role().equals("EMPLOYEE") && newStatus==TicketStatus.CLOSED) || (actor().role().equals("TECHNICIAN") && (newStatus==TicketStatus.IN_PROGRESS || newStatus==TicketStatus.RESOLVED)))));
        // Validate requested transition

        validateStatusTransition(
                oldStatus,
                newStatus
        );


        // Work cannot start without a technician

        if (newStatus == TicketStatus.IN_PROGRESS
                && ticket.getTechnicianId() == null) {

            throw new BusinessRuleException(
                    "Ticket must have an assigned technician"
            );
        }


        LocalDateTime now =
                LocalDateTime.now().withNano(0);


        // Preserve existing timestamps

        LocalDateTime resolvedAt =
                ticket.getResolvedAt();

        LocalDateTime closedAt =
                ticket.getClosedAt();


        // Generate resolution timestamp

        if (newStatus == TicketStatus.RESOLVED) {

            resolvedAt = now;
        }


        // Generate closure timestamp

        if (newStatus == TicketStatus.CLOSED) {

            if (resolvedAt == null) {

                throw new BusinessRuleException(
                        "Ticket must be resolved before closure"
                );
            }

            closedAt = now;
        }


        // Update database

        int updatedRows =
                ticketRepository.updateStatus(
                        ticketId,
                        newStatus,
                        now,
                        resolvedAt,
                        closedAt
                );

        if (updatedRows != 1) {

            throw new IllegalStateException(
                    "Ticket status update failed"
            );
        }


        // Prepare history remarks

        String remarks = request.remarks();

        if (remarks == null || remarks.isBlank()) {

            remarks = "Status changed from "
                    + oldStatus
                    + " to "
                    + newStatus;

        } else {

            remarks = remarks.trim();
        }


        // Insert history record

        addHistory(
                ticketId,
                oldStatus,
                newStatus,
                now,
                remarks
        );


        return getTicketById(ticketId);
    }


    // ==========================================
    // 9. VALIDATE STATUS TRANSITION
    // ==========================================

    private void validateStatusTransition(
            TicketStatus currentStatus,
            TicketStatus requestedStatus) {

        if (requestedStatus == null) {

            throw new BusinessRuleException(
                    "Ticket status is required"
            );
        }


        // Assignment must use assignTicket()

        if (requestedStatus == TicketStatus.ASSIGNED) {

            throw new BusinessRuleException(
                    "Use technician assignment to assign a ticket"
            );
        }


        boolean validTransition = switch (currentStatus) {

            case OPEN -> false;

            case ASSIGNED ->
                    requestedStatus == TicketStatus.IN_PROGRESS;

            case IN_PROGRESS ->
                    requestedStatus == TicketStatus.RESOLVED;

            case RESOLVED ->
                    requestedStatus == TicketStatus.CLOSED;

            case CLOSED -> false;
        };


        if (!validTransition) {

            throw new BusinessRuleException(
                    "Invalid ticket status transition: "
                    + currentStatus
                    + " to "
                    + requestedStatus
            );
        }
    }


    // ==========================================
    // 10. CREATE AUDIT HISTORY
    // ==========================================

    private void addHistory(
            Long ticketId,
            TicketStatus oldStatus,
            TicketStatus newStatus,
            LocalDateTime changedAt,
            String remarks) {

        TicketHistory history =
                new TicketHistory();

        history.setTicketId(ticketId);

        history.setOldStatus(oldStatus);

        history.setNewStatus(newStatus);

        history.setChangedAt(changedAt);

        history.setRemarks(remarks);
        history.setChangedByUserId(actor()==null ? null : actor().id());


        int insertedRows =
                ticketHistoryRepository.save(history);

        if (insertedRows != 1) {

            throw new IllegalStateException(
                    "Ticket history could not be created"
            );
        }
    }


    // ==========================================
    // 11. RETRIEVE AND LOCK TICKET
    // ==========================================

    private Ticket requireTicketForUpdate(
            Long ticketId) {

        return ticketRepository
                .findByIdForUpdate(ticketId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Ticket not found with ID: "
                                + ticketId
                        )
                );
    }
}