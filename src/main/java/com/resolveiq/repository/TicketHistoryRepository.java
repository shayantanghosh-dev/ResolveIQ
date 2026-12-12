package com.resolveiq.repository;

import com.resolveiq.model.TicketHistory;
import com.resolveiq.enums.TicketStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class TicketHistoryRepository {

    private final JdbcTemplate jdbcTemplate;

    public TicketHistoryRepository(
            JdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;
    }


    // ==========================================
    // 1. HISTORY ROW MAPPER
    // ==========================================

    private final RowMapper<TicketHistory> historyRowMapper =
            (rs, rowNum) -> {

                TicketHistory history =
                        new TicketHistory();

                history.setHistoryId(
                        rs.getLong("history_id")
                );

                history.setTicketId(
                        rs.getLong("ticket_id")
                );

                String oldStatus =
                        rs.getString("old_status");

                history.setOldStatus(
                        oldStatus == null
                                ? null
                                : TicketStatus.valueOf(
                                        oldStatus
                                )
                );

                history.setNewStatus(
                        TicketStatus.valueOf(
                                rs.getString("new_status")
                        )
                );

                history.setChangedAt(
                        rs.getObject(
                                "changed_at",
                                LocalDateTime.class
                        )
                );

                history.setRemarks(
                        rs.getString("remarks")
                );

                history.setChangedByUserId(rs.getObject("changed_by_user_id",Long.class));
                return history;
            };


    // ==========================================
    // 2. INSERT HISTORY RECORD
    // ==========================================

    public int save(TicketHistory history) {

        String sql = """
                INSERT INTO ticket_history (
                    ticket_id,
                    old_status,
                    new_status,
                    changed_at,
                    remarks, changed_by_user_id
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        return jdbcTemplate.update(
                sql,

                history.getTicketId(),

                history.getOldStatus() == null
                        ? null
                        : history.getOldStatus().name(),

                history.getNewStatus().name(),

                history.getChangedAt(),

                history.getRemarks(), history.getChangedByUserId()
        );
    }


    // ==========================================
    // 3. RETRIEVE HISTORY FOR A TICKET
    // ==========================================

    public List<TicketHistory> findByTicketId(
            Long ticketId) {

        String sql = """
                SELECT *
                FROM ticket_history
                WHERE ticket_id = ?
                ORDER BY changed_at ASC, history_id ASC
                """;

        return jdbcTemplate.query(
                sql,
                historyRowMapper,
                ticketId
        );
    }
}