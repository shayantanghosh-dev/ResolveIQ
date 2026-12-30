CREATE OR REPLACE VIEW vw_ticket_details AS

SELECT
    t.ticket_id,
    t.title,
    t.description,

    e.employee_id,
    e.name AS employee_name,
    e.department,

    tech.technician_id,

    COALESCE(
        tech.name,
        'Unassigned'
    ) AS technician_name,

    c.category_id,
    c.category_name,

    s.sla_policy_id,
    s.priority,

    t.status,
    t.created_at,
    t.updated_at,
    t.sla_deadline,
    t.resolved_at,
    t.closed_at,

    CASE

        WHEN t.resolved_at IS NOT NULL
             AND t.resolved_at <= t.sla_deadline
            THEN 'RESOLVED_WITHIN_SLA'

        WHEN t.resolved_at IS NOT NULL
             AND t.resolved_at > t.sla_deadline
            THEN 'RESOLVED_LATE'

        WHEN NOW() > t.sla_deadline
            THEN 'OVERDUE'

        ELSE 'WITHIN_SLA'

    END AS sla_status

FROM tickets t

INNER JOIN employees e
    ON t.employee_id = e.employee_id

LEFT JOIN technicians tech
    ON t.technician_id = tech.technician_id

INNER JOIN categories c
    ON t.category_id = c.category_id

INNER JOIN sla_policies s
    ON t.sla_policy_id = s.sla_policy_id;


