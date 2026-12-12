package com.resolveiq.service;

import com.resolveiq.dto.CreateTicketRequest;
import com.resolveiq.dto.AssignTicketRequest;
import com.resolveiq.dto.UpdateTicketStatusRequest;
import com.resolveiq.dto.TicketDetailsResponse;
import com.resolveiq.dto.DashboardSummary;

import com.resolveiq.enums.Priority;
import com.resolveiq.enums.TicketStatus;

import com.resolveiq.model.Technician;
import com.resolveiq.model.TicketHistory;

import com.resolveiq.repository.TicketRepository;
import com.resolveiq.repository.SlaPolicyRepository;

import com.resolveiq.exception.BusinessRuleException;
import com.resolveiq.exception.ResourceNotFoundException;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.validation.ConstraintViolationException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ServiceIntegrationTest {

    @Autowired
    private MasterDataService masterDataService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private SlaPolicyRepository slaPolicyRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;


    // ==========================================
    // HELPER: CREATE A VALID TEST TICKET
    // ==========================================

    private TicketDetailsResponse createTestTicket() {

        CreateTicketRequest request =
                new CreateTicketRequest(
                        "Service integration test",
                        "Temporary ticket for business rule testing",
                        1,
                        1,
                        Priority.HIGH
                );

        return ticketService.createTicket(request);
    }


    // ==========================================
    // HELPER: GET ACTIVE TECHNICIAN
    // ==========================================

    private Integer getActiveTechnicianId() {

        return masterDataService
                .getActiveTechnicians()
                .get(0)
                .getTechnicianId();
    }


    // ==========================================
    // TEST 1: MASTER DATA
    // ==========================================

    @Test
    void testMasterData() {

        assertFalse(
                masterDataService
                        .getAllEmployees().isEmpty()
        );

        assertFalse(
                masterDataService
                        .getAllCategories().isEmpty()
        );

        assertFalse(
                masterDataService
                        .getAllTechnicians().isEmpty()
        );

        assertFalse(
                masterDataService
                        .getActiveTechnicians().isEmpty()
        );

        assertEquals(
                4,
                masterDataService
                        .getAllSlaPolicies().size()
        );

        System.out.println(
                "Master data service successful"
        );
    }


    // ==========================================
    // TEST 2: VALID TICKET CREATION
    // ==========================================

    @Test
    void testCreateTicket() {

        TicketDetailsResponse ticket =
                createTestTicket();

        assertNotNull(ticket.ticketId());

        assertEquals(
                TicketStatus.OPEN,
                ticket.status()
        );

        assertEquals(
                Priority.HIGH,
                ticket.priority()
        );

        assertNull(ticket.technicianId());

        assertNull(ticket.resolvedAt());

        assertNull(ticket.closedAt());

        int resolutionHours = slaPolicyRepository
                .findByPriority(Priority.HIGH)
                .orElseThrow()
                .getResolutionHours();

        assertEquals(
                ticket.createdAt()
                        .plusHours(resolutionHours),
                ticket.slaDeadline()
        );

        List<TicketHistory> history =
                ticketService.getTicketHistory(
                        ticket.ticketId()
                );

        assertEquals(1, history.size());

        assertNull(
                history.get(0).getOldStatus()
        );

        assertEquals(
                TicketStatus.OPEN,
                history.get(0).getNewStatus()
        );

        System.out.println(
                "Ticket creation and SLA calculation successful"
        );
    }


    // ==========================================
    // TEST 3: INVALID EMPLOYEE
    // ==========================================

    @Test
    void testInvalidEmployee() {

        CreateTicketRequest request =
                new CreateTicketRequest(
                        "Invalid employee test",
                        "Testing nonexistent employee",
                        Integer.MAX_VALUE,
                        1,
                        Priority.HIGH
                );

        assertThrows(
                ResourceNotFoundException.class,
                () -> ticketService.createTicket(request)
        );
    }


    // ==========================================
    // TEST 4: INVALID CATEGORY
    // ==========================================

    @Test
    void testInvalidCategory() {

        CreateTicketRequest request =
                new CreateTicketRequest(
                        "Invalid category test",
                        "Testing nonexistent category",
                        1,
                        Integer.MAX_VALUE,
                        Priority.HIGH
                );

        assertThrows(
                ResourceNotFoundException.class,
                () -> ticketService.createTicket(request)
        );
    }


    // ==========================================
    // TEST 5: VALID TECHNICIAN ASSIGNMENT
    // ==========================================

    @Test
    void testAssignActiveTechnician() {

        TicketDetailsResponse ticket =
                createTestTicket();

        Integer technicianId =
                getActiveTechnicianId();

        TicketDetailsResponse assigned =
                ticketService.assignTicket(
                        ticket.ticketId(),
                        new AssignTicketRequest(
                                technicianId
                        )
                );

        assertEquals(
                TicketStatus.ASSIGNED,
                assigned.status()
        );

        assertEquals(
                technicianId,
                assigned.technicianId()
        );

        assertEquals(
                ticket.slaDeadline(),
                assigned.slaDeadline()
        );

        assertEquals(
                2,
                ticketService.getTicketHistory(
                        ticket.ticketId()
                ).size()
        );

        System.out.println(
                "Technician assignment successful"
        );
    }


    // ==========================================
    // TEST 6: INACTIVE TECHNICIAN
    // ==========================================

    @Test
    void testAssignInactiveTechnician() {

        TicketDetailsResponse ticket =
                createTestTicket();

        Technician inactiveTechnician =
                masterDataService
                        .getAllTechnicians()
                        .stream()
                        .filter(technician ->
                                !Boolean.TRUE.equals(
                                        technician.getIsActive()
                                )
                        )
                        .findFirst()
                        .orElseThrow();

        assertThrows(
                BusinessRuleException.class,
                () -> ticketService.assignTicket(
                        ticket.ticketId(),
                        new AssignTicketRequest(
                                inactiveTechnician
                                        .getTechnicianId()
                        )
                )
        );
    }


    // ==========================================
    // TEST 7: NONEXISTENT TECHNICIAN
    // ==========================================

    @Test
    void testAssignInvalidTechnician() {

        TicketDetailsResponse ticket =
                createTestTicket();

        assertThrows(
                ResourceNotFoundException.class,
                () -> ticketService.assignTicket(
                        ticket.ticketId(),
                        new AssignTicketRequest(
                                Integer.MAX_VALUE
                        )
                )
        );
    }


    // ==========================================
    // TEST 8: INVALID STATUS TRANSITION
    // ==========================================

    @Test
    void testInvalidStatusTransition() {

        TicketDetailsResponse ticket =
                createTestTicket();

        assertThrows(
                BusinessRuleException.class,
                () -> ticketService.updateTicketStatus(
                        ticket.ticketId(),
                        new UpdateTicketStatusRequest(
                                TicketStatus.CLOSED,
                                "Invalid transition"
                        )
                )
        );
    }


    // ==========================================
    // TEST 9: BYPASS ASSIGNMENT OPERATION
    // ==========================================

    @Test
    void testCannotAssignThroughStatusUpdate() {

        TicketDetailsResponse ticket =
                createTestTicket();

        assertThrows(
                BusinessRuleException.class,
                () -> ticketService.updateTicketStatus(
                        ticket.ticketId(),
                        new UpdateTicketStatusRequest(
                                TicketStatus.ASSIGNED,
                                "Attempt to bypass assignment"
                        )
                )
        );
    }


    // ==========================================
    // TEST 10: COMPLETE TICKET LIFECYCLE
    // ==========================================

    @Test
    void testCompleteTicketLifecycle() {

        TicketDetailsResponse created =
                createTestTicket();

        Long ticketId = created.ticketId();


        // OPEN -> ASSIGNED

        TicketDetailsResponse assigned =
                ticketService.assignTicket(
                        ticketId,
                        new AssignTicketRequest(
                                getActiveTechnicianId()
                        )
                );

        assertEquals(
                TicketStatus.ASSIGNED,
                assigned.status()
        );


        // ASSIGNED -> IN_PROGRESS

        TicketDetailsResponse inProgress =
                ticketService.updateTicketStatus(
                        ticketId,
                        new UpdateTicketStatusRequest(
                                TicketStatus.IN_PROGRESS,
                                "Technician started working"
                        )
                );

        assertEquals(
                TicketStatus.IN_PROGRESS,
                inProgress.status()
        );

        assertNull(inProgress.resolvedAt());

        assertNull(inProgress.closedAt());


        // IN_PROGRESS -> RESOLVED

        TicketDetailsResponse resolved =
                ticketService.updateTicketStatus(
                        ticketId,
                        new UpdateTicketStatusRequest(
                                TicketStatus.RESOLVED,
                                "Issue successfully fixed"
                        )
                );

        assertEquals(
                TicketStatus.RESOLVED,
                resolved.status()
        );

        assertNotNull(resolved.resolvedAt());

        assertNull(resolved.closedAt());


        // RESOLVED -> CLOSED

        TicketDetailsResponse closed =
                ticketService.updateTicketStatus(
                        ticketId,
                        new UpdateTicketStatusRequest(
                                TicketStatus.CLOSED,
                                "Employee confirmed resolution"
                        )
                );

        assertEquals(
                TicketStatus.CLOSED,
                closed.status()
        );

        assertNotNull(closed.closedAt());

        assertEquals(
                resolved.resolvedAt(),
                closed.resolvedAt()
        );

        assertEquals(
                created.slaDeadline(),
                closed.slaDeadline()
        );

        assertFalse(
                closed.closedAt()
                        .isBefore(closed.resolvedAt())
        );


        // Verify audit history

        List<TicketHistory> history =
                ticketService.getTicketHistory(ticketId);

        assertEquals(5, history.size());

        List<TicketStatus> expectedStatuses = List.of(
                TicketStatus.OPEN,
                TicketStatus.ASSIGNED,
                TicketStatus.IN_PROGRESS,
                TicketStatus.RESOLVED,
                TicketStatus.CLOSED
        );

        List<TicketStatus> actualStatuses =
                history.stream()
                        .map(TicketHistory::getNewStatus)
                        .toList();

        assertEquals(
                expectedStatuses,
                actualStatuses
        );

        System.out.println(
                "Complete ticket lifecycle successful"
        );

        System.out.println(
                "Audit history contains 5 records"
        );
    }


    // ==========================================
    // TEST 11: DUPLICATE ASSIGNMENT
    // ==========================================

    @Test
    void testDuplicateAssignment() {

        TicketDetailsResponse ticket =
                createTestTicket();

        AssignTicketRequest request =
                new AssignTicketRequest(
                        getActiveTechnicianId()
                );

        ticketService.assignTicket(
                ticket.ticketId(),
                request
        );

        assertThrows(
                BusinessRuleException.class,
                () -> ticketService.assignTicket(
                        ticket.ticketId(),
                        request
                )
        );
    }


    // ==========================================
    // TEST 12: MODIFY CLOSED TICKET
    // ==========================================

    @Test
    void testCannotModifyClosedTicket() {

        TicketDetailsResponse ticket =
                createTestTicket();

        Long ticketId = ticket.ticketId();

        ticketService.assignTicket(
                ticketId,
                new AssignTicketRequest(
                        getActiveTechnicianId()
                )
        );

        ticketService.updateTicketStatus(
                ticketId,
                new UpdateTicketStatusRequest(
                        TicketStatus.IN_PROGRESS,
                        "Work started"
                )
        );

        ticketService.updateTicketStatus(
                ticketId,
                new UpdateTicketStatusRequest(
                        TicketStatus.RESOLVED,
                        "Issue fixed"
                )
        );

        ticketService.updateTicketStatus(
                ticketId,
                new UpdateTicketStatusRequest(
                        TicketStatus.CLOSED,
                        "Ticket closed"
                )
        );

        assertThrows(
                BusinessRuleException.class,
                () -> ticketService.updateTicketStatus(
                        ticketId,
                        new UpdateTicketStatusRequest(
                                TicketStatus.IN_PROGRESS,
                                "Attempt to reopen"
                        )
                )
        );
    }


    // ==========================================
    // TEST 13: NONEXISTENT TICKET
    // ==========================================

    @Test
    void testTicketNotFound() {

        assertThrows(
                ResourceNotFoundException.class,
                () -> ticketService.getTicketById(
                        Long.MAX_VALUE
                )
        );
    }


    // ==========================================
    // TEST 14: DASHBOARD DATA
    // ==========================================

    @Test
    void testDashboardData() {

        DashboardSummary summary =
                dashboardService.getSummary();

        assertNotNull(summary);

        assertTrue(
                summary.totalTickets() > 0
        );

        assertEquals(
                summary.totalTickets(),
                summary.activeTickets()
                        + summary.completedTickets()
        );

        Map<String, Object> dashboard =
                dashboardService.getDashboardData();

        assertEquals(8, dashboard.size());

        assertTrue(
                dashboard.containsKey("summary")
        );

        assertTrue(
                dashboard.containsKey("statusDistribution")
        );

        assertTrue(
                dashboard.containsKey("categoryDistribution")
        );

        assertTrue(
                dashboard.containsKey("priorityDistribution")
        );

        assertTrue(
                dashboard.containsKey("departmentDistribution")
        );

        assertTrue(
                dashboard.containsKey("monthlyTrends")
        );

        assertTrue(
                dashboard.containsKey("technicianWorkload")
        );

        assertTrue(
                dashboard.containsKey("slaDistribution")
        );

        System.out.println(
                "Dashboard service successful"
        );
    }


    // ==========================================
    // TEST 15: SEARCH AND FILTER
    // ==========================================

    @Test
    void testSearchTickets() {

        TicketDetailsResponse ticket =
                createTestTicket();

        List<TicketDetailsResponse> results =
                ticketService.searchTickets(
                        "Service integration test",
                        TicketStatus.OPEN,
                        Priority.HIGH,
                        1,
                        null,
                        null
                );

        assertFalse(results.isEmpty());

        assertTrue(
                results.stream()
                        .anyMatch(result ->
                                result.ticketId()
                                        .equals(ticket.ticketId())
                        )
        );

        assertTrue(
                results.stream()
                        .allMatch(result ->
                                result.status() == TicketStatus.OPEN
                                && result.priority() == Priority.HIGH
                        )
        );
    }


    // ==========================================
    // TEST 16: INVALID REQUEST VALIDATION
    // ==========================================

    @Test
    void testBlankTicketTitle() {

        CreateTicketRequest request =
                new CreateTicketRequest(
                        "   ",
                        "Testing invalid ticket title",
                        1,
                        1,
                        Priority.HIGH
                );

        assertThrows(
                ConstraintViolationException.class,
                () -> ticketService.createTicket(request)
        );
    }


    // ==========================================
    // TEST 17: TRANSACTION ROLLBACK
    // ==========================================

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void testTransactionRollback() {

        String uniqueTitle =
                "Rollback test " + UUID.randomUUID();

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(
                        transactionManager
                );

        assertThrows(
                BusinessRuleException.class,
                () -> transactionTemplate
                        .executeWithoutResult(status -> {

                            TicketDetailsResponse ticket =
                                    ticketService.createTicket(
                                            new CreateTicketRequest(
                                                    uniqueTitle,
                                                    "Testing transaction rollback",
                                                    1,
                                                    1,
                                                    Priority.HIGH
                                            )
                                    );

                            assertNotNull(ticket.ticketId());

                            // Deliberately trigger a failure
                            // after ticket and history insertion

                            ticketService.updateTicketStatus(
                                    ticket.ticketId(),
                                    new UpdateTicketStatusRequest(
                                            TicketStatus.CLOSED,
                                            "Invalid transition"
                                    )
                            );
                        })
        );

        List<TicketDetailsResponse> results =
                ticketRepository.search(
                        uniqueTitle,
                        null,
                        null,
                        null,
                        null,
                        null
                );

        assertTrue(results.isEmpty());

        System.out.println(
                "Transaction rollback successful"
        );
    }
}