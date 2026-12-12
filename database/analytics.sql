
-- =====================================================
-- ResolveIQ - IT Service Desk and SLA Management System
-- File: analytics.sql
-- Purpose: Dashboard KPIs and operational analytics
-- =====================================================

USE resolveiq;


-- =====================================================
-- 1. TOTAL TICKETS
-- =====================================================

SELECT
    COUNT(*) AS total_tickets
FROM tickets;


-- =====================================================
-- 2. ACTIVE TICKETS
-- =====================================================

SELECT
    COUNT(*) AS active_tickets
FROM tickets
WHERE status IN (
    'OPEN',
    'ASSIGNED',
    'IN_PROGRESS'
);


-- =====================================================
-- 3. COMPLETED TICKETS
-- =====================================================

SELECT
    COUNT(*) AS completed_tickets
FROM tickets
WHERE status IN (
    'RESOLVED',
    'CLOSED'
);


-- =====================================================
-- 4. CURRENTLY OVERDUE TICKETS
-- =====================================================

SELECT
    COUNT(*) AS overdue_tickets
FROM tickets
WHERE resolved_at IS NULL
AND NOW() > sla_deadline;


-- =====================================================
-- 5. AVERAGE RESOLUTION TIME
-- =====================================================

SELECT
    ROUND(
        AVG(
            TIMESTAMPDIFF(
                MINUTE,
                created_at,
                resolved_at
            )
        ) / 60.0,
        2
    ) AS average_resolution_hours
FROM tickets
WHERE resolved_at IS NOT NULL;


-- =====================================================
-- 6. SLA COMPLIANCE RATE
-- =====================================================

SELECT
    ROUND(
        100.0 * SUM(
            CASE
                WHEN resolved_at <= sla_deadline
                    THEN 1
                ELSE 0
            END
        ) / NULLIF(COUNT(*), 0),
        2
    ) AS sla_compliance_rate
FROM tickets
WHERE resolved_at IS NOT NULL;


-- =====================================================
-- 7. TICKET STATUS DISTRIBUTION
-- =====================================================

SELECT
    status,
    COUNT(*) AS ticket_count
FROM tickets
GROUP BY status
ORDER BY status;


-- =====================================================
-- 8. CATEGORY-WISE TICKET DISTRIBUTION
-- =====================================================

SELECT
    c.category_id,
    c.category_name,
    COUNT(t.ticket_id) AS ticket_count

FROM categories c

LEFT JOIN tickets t
    ON c.category_id = t.category_id

GROUP BY
    c.category_id,
    c.category_name

ORDER BY ticket_count DESC, c.category_name;


-- =====================================================
-- 9. DEPARTMENT-WISE TICKET DISTRIBUTION
-- =====================================================

SELECT
    e.department,
    COUNT(t.ticket_id) AS ticket_count

FROM employees e

INNER JOIN tickets t
    ON e.employee_id = t.employee_id

GROUP BY e.department

ORDER BY ticket_count DESC, e.department;


-- =====================================================
-- 10. PRIORITY-WISE TICKET DISTRIBUTION
-- =====================================================

SELECT
    s.priority,
    COUNT(t.ticket_id) AS ticket_count

FROM sla_policies s

LEFT JOIN tickets t
    ON s.sla_policy_id = t.sla_policy_id

GROUP BY
    s.sla_policy_id,
    s.priority

ORDER BY s.sla_policy_id;


-- =====================================================
-- 11. TECHNICIAN WORKLOAD
-- =====================================================

SELECT
    tech.technician_id,
    tech.name AS technician_name,
    tech.specialization,
    COUNT(t.ticket_id) AS active_tickets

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
    tech.name,
    tech.specialization

ORDER BY active_tickets DESC, tech.technician_id;


-- =====================================================
-- 12. MONTHLY TICKET TRENDS
-- =====================================================

SELECT
    DATE_FORMAT(
        created_at,
        '%Y-%m'
    ) AS ticket_month,

    COUNT(*) AS total_tickets

FROM tickets

GROUP BY DATE_FORMAT(created_at, '%Y-%m')

ORDER BY ticket_month;


-- =====================================================
-- 13. SLA STATUS DISTRIBUTION
-- =====================================================

SELECT
    sla_status,
    COUNT(*) AS ticket_count

FROM vw_ticket_details

GROUP BY sla_status

ORDER BY sla_status;


-- =====================================================
-- END OF ANALYTICS QUERIES
-- =====================================================
