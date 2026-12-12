package com.resolveiq.repository;

import com.resolveiq.dto.ChartData;
import com.resolveiq.dto.DashboardSummary;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class DashboardRepository {

    private final JdbcTemplate jdbcTemplate;

    public DashboardRepository(
            JdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;
    }


    // ==========================================
    // 1. REUSABLE CHART DATA ROW MAPPER
    // ==========================================

    private final RowMapper<ChartData> chartRowMapper =
            (rs, rowNum) -> new ChartData(
                    rs.getString("label"),
                    rs.getLong("value")
            );


    // ==========================================
    // 2. DASHBOARD KPI SUMMARY
    // ==========================================

    public DashboardSummary getSummary() {

        String sql = """
                SELECT

                    COUNT(*) AS total_tickets,

                    COUNT(
                        CASE
                            WHEN status IN (
                                'OPEN',
                                'ASSIGNED',
                                'IN_PROGRESS'
                            )
                            THEN 1
                        END
                    ) AS active_tickets,

                    COUNT(
                        CASE
                            WHEN status IN (
                                'RESOLVED',
                                'CLOSED'
                            )
                            THEN 1
                        END
                    ) AS completed_tickets,

                    COUNT(
                        CASE
                            WHEN resolved_at IS NULL
                            AND NOW() > sla_deadline
                            THEN 1
                        END
                    ) AS overdue_tickets,

                    ROUND(
                        AVG(
                            TIMESTAMPDIFF(
                                MINUTE,
                                created_at,
                                resolved_at
                            )
                        ) / 60.0,
                        2
                    ) AS average_resolution_hours,

                    ROUND(
                        100.0 * COUNT(
                            CASE
                                WHEN resolved_at IS NOT NULL
                                AND resolved_at <= sla_deadline
                                THEN 1
                            END
                        ) / NULLIF(
                            COUNT(resolved_at),
                            0
                        ),
                        2
                    ) AS sla_compliance_rate

                FROM tickets
                """;

        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> new DashboardSummary(

                        rs.getLong("total_tickets"),

                        rs.getLong("active_tickets"),

                        rs.getLong("completed_tickets"),

                        rs.getLong("overdue_tickets"),

                        rs.getObject(
                                "average_resolution_hours",
                                Double.class
                        ),

                        rs.getObject(
                                "sla_compliance_rate",
                                Double.class
                        )
                )
        );
    }


    // ==========================================
    // 3. TICKET STATUS DISTRIBUTION
    // ==========================================

    public List<ChartData> getStatusDistribution() {

        String sql = """
                SELECT
                    status AS label,
                    COUNT(*) AS value
                FROM tickets
                GROUP BY status
                ORDER BY status
                """;

        return jdbcTemplate.query(
                sql,
                chartRowMapper
        );
    }


    // ==========================================
    // 4. CATEGORY DISTRIBUTION
    // ==========================================

    public List<ChartData> getCategoryDistribution() {

        String sql = """
                SELECT
                    c.category_name AS label,
                    COUNT(t.ticket_id) AS value

                FROM categories c

                LEFT JOIN tickets t
                    ON c.category_id = t.category_id

                GROUP BY
                    c.category_id,
                    c.category_name

                ORDER BY value DESC, label
                """;

        return jdbcTemplate.query(
                sql,
                chartRowMapper
        );
    }


    // ==========================================
    // 5. PRIORITY DISTRIBUTION
    // ==========================================

    public List<ChartData> getPriorityDistribution() {

        String sql = """
                SELECT
                    s.priority AS label,
                    COUNT(t.ticket_id) AS value

                FROM sla_policies s

                LEFT JOIN tickets t
                    ON s.sla_policy_id = t.sla_policy_id

                GROUP BY
                    s.sla_policy_id,
                    s.priority

                ORDER BY s.sla_policy_id
                """;

        return jdbcTemplate.query(
                sql,
                chartRowMapper
        );
    }


    // ==========================================
    // 6. DEPARTMENT DISTRIBUTION
    // ==========================================

    public List<ChartData> getDepartmentDistribution() {

        String sql = """
                SELECT
                    e.department AS label,
                    COUNT(t.ticket_id) AS value

                FROM employees e

                LEFT JOIN tickets t
                    ON e.employee_id = t.employee_id

                GROUP BY e.department

                ORDER BY value DESC, label
                """;

        return jdbcTemplate.query(
                sql,
                chartRowMapper
        );
    }


    // ==========================================
    // 7. MONTHLY TICKET TRENDS
    // ==========================================

    public List<ChartData> getMonthlyTrends() {

        String sql = """
                SELECT
                    DATE_FORMAT(
                        created_at,
                        '%Y-%m'
                    ) AS label,

                    COUNT(*) AS value

                FROM tickets

                GROUP BY DATE_FORMAT(
                    created_at,
                    '%Y-%m'
                )

                ORDER BY label
                """;

        return jdbcTemplate.query(
                sql,
                chartRowMapper
        );
    }


    // ==========================================
    // 8. TECHNICIAN WORKLOAD
    // ==========================================

    public List<ChartData> getTechnicianWorkload() {

        String sql = """
                SELECT
                    tech.name AS label,
                    COUNT(t.ticket_id) AS value

                FROM technicians tech

                LEFT JOIN tickets t
                    ON tech.technician_id = t.technician_id

                    AND t.status IN (
                        'ASSIGNED',
                        'IN_PROGRESS'
                    )

                WHERE tech.is_active = TRUE

                GROUP BY
                    tech.technician_id,
                    tech.name

                ORDER BY value DESC, label
                """;

        return jdbcTemplate.query(
                sql,
                chartRowMapper
        );
    }


    // ==========================================
    // 9. SLA STATUS DISTRIBUTION
    // ==========================================

    public List<ChartData> getSlaDistribution() {

        String sql = """
                SELECT
                    sla_status AS label,
                    COUNT(*) AS value

                FROM vw_ticket_details

                GROUP BY sla_status

                ORDER BY sla_status
                """;

        return jdbcTemplate.query(
                sql,
                chartRowMapper
        );
    }
}