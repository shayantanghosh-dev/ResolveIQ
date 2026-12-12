-- Read-only checks; run against the local demonstration database.
USE resolveiq;
SELECT COUNT(*) AS total_tickets FROM tickets;
SELECT status, COUNT(*) AS ticket_count FROM tickets GROUP BY status;
SELECT sla_status, COUNT(*) AS ticket_count FROM vw_ticket_details GROUP BY sla_status;
SELECT COUNT(*) AS orphaned_history FROM ticket_history h LEFT JOIN tickets t ON h.ticket_id=t.ticket_id WHERE t.ticket_id IS NULL;
SELECT ticket_id, title, status FROM tickets WHERE (status IN ('ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED') AND technician_id IS NULL) OR (status IN ('RESOLVED','CLOSED') AND resolved_at IS NULL) OR (status='CLOSED' AND closed_at IS NULL) OR closed_at < resolved_at;
SELECT ticket_id,title,status FROM tickets WHERE title IN ('Session 9 Frontend Integration Test','Session 10 Analytics Test','Session 11 E2E Test','Session 11 XSS Test');
