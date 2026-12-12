package com.resolveiq.repository;

import com.resolveiq.dto.DashboardSummary;
import com.resolveiq.dto.TicketDetailsResponse;

import com.resolveiq.enums.Priority;
import com.resolveiq.enums.TicketStatus;

import com.resolveiq.model.Ticket;
import com.resolveiq.model.TicketHistory;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RepositoryIntegrationTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private TechnicianRepository technicianRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SlaPolicyRepository slaPolicyRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TicketHistoryRepository ticketHistoryRepository;

    @Autowired
    private DashboardRepository dashboardRepository;


    // ==========================================
    // TEST 1: EMPLOYEES
    // ==========================================

    @Test
    void testEmployees() {

        assertFalse(
                employeeRepository.findAll().isEmpty()
        );

        assertTrue(
                employeeRepository.existsById(1)
        );

        assertTrue(
                employeeRepository.findById(1).isPresent()
        );

        System.out.println(
                "Employees: "
                + employeeRepository.findAll().size()
        );
    }


    // ==========================================
    // TEST 2: TECHNICIANS
    // ==========================================

    @Test
    void testTechnicians() {

        assertFalse(
                technicianRepository.findAll().isEmpty()
        );

        assertFalse(
                technicianRepository.findAllActive().isEmpty()
        );

        assertTrue(
                technicianRepository.findAllActive()
                        .stream()
                        .allMatch(technician ->
                                Boolean.TRUE.equals(
                                        technician.getIsActive()
                                )
                        )
        );

        System.out.println(
                "Technicians: "
                + technicianRepository.findAll().size()
        );

        System.out.println(
                "Active technicians: "
                + technicianRepository.findAllActive().size()
        );
    }


    // ==========================================
    // TEST 3: CATEGORIES
    // ==========================================

    @Test
    void testCategories() {

        assertFalse(
                categoryRepository.findAll().isEmpty()
        );

        assertTrue(
                categoryRepository.existsById(1)
        );

        assertTrue(
                categoryRepository.findById(1).isPresent()
        );

        System.out.println(
                "Categories: "
                + categoryRepository.findAll().size()
        );
    }


    // ==========================================
    // TEST 4: SLA POLICIES
    // ==========================================

    @Test
    void testSlaPolicies() {

        assertEquals(
                4,
                slaPolicyRepository.findAll().size()
        );

        assertEquals(
                8,
                slaPolicyRepository
                        .findByPriority(Priority.HIGH)
                        .orElseThrow()
                        .getResolutionHours()
                        .intValue()
        );

        System.out.println(
                "SLA policies: "
                + slaPolicyRepository.findAll().size()
        );
    }


    // ==========================================
    // TEST 5: RETRIEVE TICKETS
    // ==========================================

    @Test
    void testTickets() {

        List<TicketDetailsResponse> tickets =
                ticketRepository.findAll();

        assertFalse(tickets.isEmpty());

        Long ticketId = tickets.get(0).ticketId();

        assertTrue(
                ticketRepository.findById(ticketId)
                        .isPresent()
        );

        assertTrue(
                ticketRepository.findDetailsById(ticketId)
                        .isPresent()
        );

        System.out.println(
                "Tickets: " + tickets.size()
        );
    }


    // ==========================================
    // TEST 6: SEARCH AND FILTER
    // ==========================================

    @Test
    void testTicketSearch() {

        List<TicketDetailsResponse> tickets =
                ticketRepository.search(
                        null,
                        TicketStatus.OPEN,
                        null,
                        null,
                        null,
                        null
                );

        assertFalse(tickets.isEmpty());

        assertTrue(
                tickets.stream().allMatch(ticket ->
                        ticket.status() == TicketStatus.OPEN
                )
        );

        List<TicketDetailsResponse> allTickets =
                ticketRepository.search(
                        null,
                        null,
                        null,
                        null,
                        null,
                        null
                );

        assertEquals(
                ticketRepository.findAll().size(),
                allTickets.size()
        );

        System.out.println(
                "Open tickets: " + tickets.size()
        );
    }


    // ==========================================
    // TEST 7: TICKET HISTORY
    // ==========================================

    @Test
    void testTicketHistory() {

        Long ticketId =
                ticketRepository.findAll()
                        .get(0)
                        .ticketId();

        assertFalse(
                ticketHistoryRepository
                        .findByTicketId(ticketId)
                        .isEmpty()
        );

        System.out.println(
                "Ticket history retrieval successful"
        );
    }


    // ==========================================
    // TEST 8: DASHBOARD ANALYTICS
    // ==========================================

    @Test
    void testDashboard() {

        DashboardSummary summary =
                dashboardRepository.getSummary();

        assertNotNull(summary);

        assertTrue(summary.totalTickets() > 0);

        assertEquals(
                summary.totalTickets(),
                summary.activeTickets()
                        + summary.completedTickets()
        );

        assertFalse(
                dashboardRepository
                        .getStatusDistribution().isEmpty()
        );

        assertFalse(
                dashboardRepository
                        .getCategoryDistribution().isEmpty()
        );

        assertFalse(
                dashboardRepository
                        .getPriorityDistribution().isEmpty()
        );

        assertFalse(
                dashboardRepository
                        .getDepartmentDistribution().isEmpty()
        );

        assertFalse(
                dashboardRepository
                        .getMonthlyTrends().isEmpty()
        );

        assertFalse(
                dashboardRepository
                        .getTechnicianWorkload().isEmpty()
        );

        assertFalse(
                dashboardRepository
                        .getSlaDistribution().isEmpty()
        );

        System.out.println(
                "Dashboard summary: " + summary
        );
    }


    // ==========================================
    // TEST 9: INSERT AND UPDATE OPERATIONS
    // ==========================================

    @Test
    void testTicketWriteOperations() {

        LocalDateTime now =
                LocalDateTime.now().withNano(0);

        Ticket ticket = new Ticket();

        ticket.setTitle(
                "Repository integration test"
        );

        ticket.setDescription(
                "Temporary ticket for testing JDBC"
        );

        ticket.setEmployeeId(1);

        ticket.setCategoryId(1);

        ticket.setSlaPolicyId(
                slaPolicyRepository
                        .findByPriority(Priority.HIGH)
                        .orElseThrow()
                        .getSlaPolicyId()
        );

        ticket.setStatus(TicketStatus.OPEN);

        ticket.setCreatedAt(now);

        ticket.setUpdatedAt(now);

        ticket.setSlaDeadline(now.plusHours(8));

        Long ticketId = ticketRepository.save(ticket);

        assertNotNull(ticketId);

        assertTrue(
                ticketRepository.findById(ticketId)
                        .isPresent()
        );

        assertTrue(
                ticketRepository.findByIdForUpdate(ticketId)
                        .isPresent()
        );

        TicketHistory history = new TicketHistory();

        history.setTicketId(ticketId);

        history.setOldStatus(null);

        history.setNewStatus(TicketStatus.OPEN);

        history.setChangedAt(now);

        history.setRemarks("Test ticket created");

        assertEquals(
                1,
                ticketHistoryRepository.save(history)
        );

        Integer technicianId =
                technicianRepository.findAllActive()
                        .get(0)
                        .getTechnicianId();

        assertEquals(
                1,
                ticketRepository.assignTechnician(
                        ticketId,
                        technicianId,
                        TicketStatus.ASSIGNED,
                        now.plusMinutes(1)
                )
        );

        assertEquals(
                1,
                ticketRepository.updateStatus(
                        ticketId,
                        TicketStatus.IN_PROGRESS,
                        now.plusMinutes(2),
                        null,
                        null
                )
        );

        Ticket updatedTicket =
                ticketRepository.findById(ticketId)
                        .orElseThrow();

        assertEquals(
                TicketStatus.IN_PROGRESS,
                updatedTicket.getStatus()
        );

        assertEquals(
                technicianId,
                updatedTicket.getTechnicianId()
        );

        assertFalse(
                ticketHistoryRepository
                        .findByTicketId(ticketId)
                        .isEmpty()
        );

        System.out.println(
                "Ticket insert and update successful"
        );
    }
}