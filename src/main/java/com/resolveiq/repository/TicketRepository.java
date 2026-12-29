package com.resolveiq.repository;

import com.resolveiq.model.Ticket;
import com.resolveiq.dto.TicketDetailsResponse;

import com.resolveiq.enums.Priority;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.enums.SlaStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;

import java.time.LocalDateTime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class TicketRepository {

    private final JdbcTemplate jdbcTemplate;

    public TicketRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int countForEmployee(Integer employeeId) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tickets WHERE employee_id=?", Integer.class, employeeId);
    }

    // ==========================================
    // 1. BASE TICKET ROW MAPPER
    // ==========================================

    private final RowMapper<Ticket> ticketRowMapper =
            (rs, rowNum) -> {

                Ticket ticket = new Ticket();

                ticket.setTicketId(
                        rs.getLong("ticket_id")
                );

                ticket.setTitle(
                        rs.getString("title")
                );

                ticket.setDescription(
                        rs.getString("description")
                );

                ticket.setEmployeeId(
                        rs.getInt("employee_id")
                );

                ticket.setTechnicianId(
                        rs.getObject(
                                "technician_id",
                                Integer.class
                        )
                );

                ticket.setCategoryId(
                        rs.getInt("category_id")
                );

                ticket.setSlaPolicyId(
                        rs.getInt("sla_policy_id")
                );

                ticket.setStatus(
                        TicketStatus.valueOf(
                                rs.getString("status")
                        )
                );

                ticket.setCreatedAt(
                        rs.getObject(
                                "created_at",
                                LocalDateTime.class
                        )
                );

                ticket.setUpdatedAt(
                        rs.getObject(
                                "updated_at",
                                LocalDateTime.class
                        )
                );

                ticket.setSlaDeadline(
                        rs.getObject(
                                "sla_deadline",
                                LocalDateTime.class
                        )
                );

                ticket.setResolvedAt(
                        rs.getObject(
                                "resolved_at",
                                LocalDateTime.class
                        )
                );

                ticket.setClosedAt(
                        rs.getObject(
                                "closed_at",
                                LocalDateTime.class
                        )
                );

                return ticket;
            };


    // ==========================================
    // 2. TICKET DETAILS ROW MAPPER
    // ==========================================

    private final RowMapper<TicketDetailsResponse>
            ticketDetailsRowMapper = (rs, rowNum) ->

            new TicketDetailsResponse(

                    rs.getLong("ticket_id"),

                    rs.getString("title"),

                    rs.getString("description"),

                    rs.getInt("employee_id"),

                    rs.getString("employee_name"),

                    rs.getString("department"),

                    rs.getObject(
                            "technician_id",
                            Integer.class
                    ),

                    rs.getString("technician_name"),

                    rs.getInt("category_id"),

                    rs.getString("category_name"),

                    rs.getInt("sla_policy_id"),

                    Priority.valueOf(
                            rs.getString("priority")
                    ),

                    TicketStatus.valueOf(
                            rs.getString("status")
                    ),

                    rs.getObject(
                            "created_at",
                            LocalDateTime.class
                    ),

                    rs.getObject(
                            "updated_at",
                            LocalDateTime.class
                    ),

                    rs.getObject(
                            "sla_deadline",
                            LocalDateTime.class
                    ),

                    rs.getObject(
                            "resolved_at",
                            LocalDateTime.class
                    ),

                    rs.getObject(
                            "closed_at",
                            LocalDateTime.class
                    ),

                    SlaStatus.valueOf(
                            rs.getString("sla_status")
                    )
            );


    // ==========================================
    // 3. RETRIEVE ALL TICKETS
    // ==========================================

    public List<TicketDetailsResponse> findAll() {

        String sql = """
                SELECT *
                FROM vw_ticket_details
                ORDER BY created_at DESC, ticket_id DESC
                """;

        return jdbcTemplate.query(
                sql,
                ticketDetailsRowMapper
        );
    }


    // ==========================================
    // 4. FIND BASE TICKET BY ID
    // ==========================================

    public Optional<Ticket> findById(Long ticketId) {

        String sql = """
                SELECT *
                FROM tickets
                WHERE ticket_id = ?
                """;

        return jdbcTemplate.query(
                sql,
                ticketRowMapper,
                ticketId
        ).stream().findFirst();
    }


    // ==========================================
    // 5. FIND COMPLETE TICKET DETAILS
    // ==========================================

    public Optional<TicketDetailsResponse> findDetailsById(
            Long ticketId) {

        String sql = """
                SELECT *
                FROM vw_ticket_details
                WHERE ticket_id = ?
                """;

        return jdbcTemplate.query(
                sql,
                ticketDetailsRowMapper,
                ticketId
        ).stream().findFirst();
    }


    // ==========================================
    // 6. LOCK TICKET FOR TRANSACTIONAL UPDATE
    // ==========================================

    public Optional<Ticket> findByIdForUpdate(
            Long ticketId) {

        String sql = """
                SELECT *
                FROM tickets
                WHERE ticket_id = ?
                FOR UPDATE
                """;

        return jdbcTemplate.query(
                sql,
                ticketRowMapper,
                ticketId
        ).stream().findFirst();
    }


    // ==========================================
    // 7. SEARCH AND FILTER TICKETS
    // ==========================================

    public List<TicketDetailsResponse> search(
            String keyword,
            TicketStatus status,
            Priority priority,
            Integer categoryId,
            Integer technicianId,
            SlaStatus slaStatus) {

        StringBuilder sql = new StringBuilder("""
                SELECT *
                FROM vw_ticket_details
                WHERE 1 = 1
                """);

        List<Object> parameters = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {

            sql.append("""
                    AND (
                        title LIKE ?
                        OR description LIKE ?
                        OR employee_name LIKE ?
                        OR technician_name LIKE ?
                    )
                    """);

            String searchValue =
                    "%" + keyword.trim() + "%";

            parameters.add(searchValue);
            parameters.add(searchValue);
            parameters.add(searchValue);
            parameters.add(searchValue);
        }

        if (status != null) {

            sql.append(" AND status = ? ");

            parameters.add(status.name());
        }

        if (priority != null) {

            sql.append(" AND priority = ? ");

            parameters.add(priority.name());
        }

        if (categoryId != null) {

            sql.append(" AND category_id = ? ");

            parameters.add(categoryId);
        }

        if (technicianId != null) {

            sql.append(" AND technician_id = ? ");

            parameters.add(technicianId);
        }

        if (slaStatus != null) {

            sql.append(" AND sla_status = ? ");

            parameters.add(slaStatus.name());
        }

        sql.append("""
                ORDER BY created_at DESC, ticket_id DESC
                """);

        return jdbcTemplate.query(
                sql.toString(),
                ticketDetailsRowMapper,
                parameters.toArray()
        );
    }


    // ==========================================
    // 8. CREATE NEW TICKET
    // ==========================================

    public Long save(Ticket ticket) {

        String sql = """
                INSERT INTO tickets (
                    title,
                    description,
                    employee_id,
                    technician_id,
                    category_id,
                    sla_policy_id,
                    status,
                    created_at,
                    updated_at,
                    sla_deadline,
                    resolved_at,
                    closed_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            PreparedStatement ps =
                    connection.prepareStatement(
                            sql,
                            new String[]{"ticket_id"}
                    );

            ps.setString(1, ticket.getTitle());

            ps.setString(2, ticket.getDescription());

            ps.setObject(3, ticket.getEmployeeId());

            ps.setObject(4, ticket.getTechnicianId());

            ps.setObject(5, ticket.getCategoryId());

            ps.setObject(6, ticket.getSlaPolicyId());

            ps.setString(7, ticket.getStatus().name());

            ps.setObject(8, ticket.getCreatedAt());

            ps.setObject(9, ticket.getUpdatedAt());

            ps.setObject(10, ticket.getSlaDeadline());

            ps.setObject(11, ticket.getResolvedAt());

            ps.setObject(12, ticket.getClosedAt());

            return ps;

        }, keyHolder);

        Number generatedKey = keyHolder.getKey();

        if (generatedKey == null) {

            throw new IllegalStateException(
                    "Unable to retrieve generated ticket ID"
            );
        }

        Long ticketId = generatedKey.longValue();

        ticket.setTicketId(ticketId);

        return ticketId;
    }


    // ==========================================
    // 9. ASSIGN TECHNICIAN
    // ==========================================

    public int assignTechnician(
            Long ticketId,
            Integer technicianId,
            TicketStatus status,
            LocalDateTime updatedAt) {

        String sql = """
                UPDATE tickets
                SET technician_id = ?,
                    status = ?,
                    updated_at = ?
                WHERE ticket_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                technicianId,
                status.name(),
                updatedAt,
                ticketId
        );
    }


    // ==========================================
    // 10. UPDATE TICKET STATUS
    // ==========================================

    public int updateStatus(
            Long ticketId,
            TicketStatus status,
            LocalDateTime updatedAt,
            LocalDateTime resolvedAt,
            LocalDateTime closedAt) {

        String sql = """
                UPDATE tickets
                SET status = ?,
                    updated_at = ?,
                    resolved_at = ?,
                    closed_at = ?
                WHERE ticket_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                status.name(),
                updatedAt,
                resolvedAt,
                closedAt,
                ticketId
        );
    }
}