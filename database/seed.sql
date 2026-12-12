
-- =====================================================
-- ResolveIQ - IT Service Desk and SLA Management System
-- File: seed.sql
-- Purpose: Populate database with demonstration data
-- =====================================================

USE resolveiq;

START TRANSACTION;

-- =====================================================
-- 1. EMPLOYEES
-- =====================================================

INSERT INTO employees
    (employee_id, name, email, department)
VALUES
    (1, 'Rahul Sharma', 'rahul@example.com', 'Finance'),
    (2, 'Sneha Das', 'sneha@example.com', 'HR'),
    (3, 'Arjun Roy', 'arjun@example.com', 'Engineering'),
    (4, 'Ananya Sen', 'ananya@example.com', 'Marketing'),
    (5, 'Vikram Singh', 'vikram@example.com', 'Operations'),
    (6, 'Riya Gupta', 'riya@example.com', 'Finance'),
    (7, 'Karan Mehta', 'karan@example.com', 'Engineering'),
    (8, 'Pooja Bose', 'pooja@example.com', 'HR'),
    (9, 'Aditya Paul', 'aditya@example.com', 'Operations'),
    (10, 'Neha Verma', 'neha@example.com', 'Marketing');


-- =====================================================
-- 2. TECHNICIANS
-- =====================================================

INSERT INTO technicians
    (technician_id, name, email, specialization, is_active)
VALUES
    (1, 'Amit Sen', 'amit@example.com', 'Network', TRUE),
    (2, 'Priya Roy', 'priya@example.com', 'Software', TRUE),
    (3, 'Rohit Das', 'rohit@example.com', 'Hardware', TRUE),
    (4, 'Sourav Paul', 'sourav@example.com', 'Security', TRUE),
    (5, 'Meera Shah', 'meera@example.com', 'Account Access', TRUE),
    (6, 'Ankit Bose', 'ankit@example.com', 'General Support', FALSE);


-- =====================================================
-- 3. TICKET CATEGORIES
-- =====================================================

INSERT INTO categories
    (category_id, category_name, description)
VALUES
    (1, 'Hardware', 'Physical computer and device issues'),
    (2, 'Software', 'Application and operating system issues'),
    (3, 'Network', 'Internet and connectivity issues'),
    (4, 'Account Access', 'Login and authentication issues'),
    (5, 'Security', 'Cybersecurity-related incidents'),
    (6, 'Other', 'General technical support requests');


-- =====================================================
-- 4. SLA POLICIES
-- =====================================================

INSERT INTO sla_policies
    (sla_policy_id, priority, resolution_hours)
VALUES
    (1, 'CRITICAL', 4),
    (2, 'HIGH', 8),
    (3, 'MEDIUM', 24),
    (4, 'LOW', 48);


-- =====================================================
-- 5. SUPPORT TICKETS
-- =====================================================

SET @seed_now = NOW();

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
VALUES

-- Ticket 1
(
    'Unable to connect to Wi-Fi',
    'Employee cannot access office Wi-Fi',
    1, 1, 3, 2, 'IN_PROGRESS',
    DATE_SUB(@seed_now, INTERVAL 3 HOUR),
    @seed_now,
    DATE_ADD(@seed_now, INTERVAL 5 HOUR),
    NULL, NULL
),

-- Ticket 2
(
    'Laptop screen not working',
    'Laptop display remains blank',
    2, 3, 1, 2, 'ASSIGNED',
    DATE_SUB(@seed_now, INTERVAL 10 HOUR),
    @seed_now,
    DATE_SUB(@seed_now, INTERVAL 2 HOUR),
    NULL, NULL
),

-- Ticket 3
(
    'Email login failure',
    'Employee cannot access company email',
    3, NULL, 4, 3, 'OPEN',
    DATE_SUB(@seed_now, INTERVAL 2 HOUR),
    @seed_now,
    DATE_ADD(@seed_now, INTERVAL 22 HOUR),
    NULL, NULL
),

-- Ticket 4
(
    'Application crashing',
    'Accounting software crashes on startup',
    4, 2, 2, 2, 'RESOLVED',
    DATE_SUB(@seed_now, INTERVAL 12 HOUR),
    DATE_SUB(@seed_now, INTERVAL 6 HOUR),
    DATE_SUB(@seed_now, INTERVAL 4 HOUR),
    DATE_SUB(@seed_now, INTERVAL 6 HOUR),
    NULL
),

-- Ticket 5
(
    'Suspicious login activity',
    'Multiple unauthorized login attempts',
    5, 4, 5, 1, 'IN_PROGRESS',
    DATE_SUB(@seed_now, INTERVAL 6 HOUR),
    @seed_now,
    DATE_SUB(@seed_now, INTERVAL 2 HOUR),
    NULL, NULL
),

-- Ticket 6
(
    'Printer not responding',
    'Office printer is unavailable',
    6, 3, 1, 4, 'CLOSED',
    DATE_SUB(@seed_now, INTERVAL 72 HOUR),
    DATE_SUB(@seed_now, INTERVAL 24 HOUR),
    DATE_SUB(@seed_now, INTERVAL 24 HOUR),
    DATE_SUB(@seed_now, INTERVAL 48 HOUR),
    DATE_SUB(@seed_now, INTERVAL 24 HOUR)
),

-- Ticket 7
(
    'Password reset required',
    'Employee forgot account password',
    7, 5, 4, 3, 'RESOLVED',
    DATE_SUB(@seed_now, INTERVAL 30 HOUR),
    DATE_SUB(@seed_now, INTERVAL 2 HOUR),
    DATE_SUB(@seed_now, INTERVAL 6 HOUR),
    DATE_SUB(@seed_now, INTERVAL 2 HOUR),
    NULL
),

-- Ticket 8
(
    'VPN connection failure',
    'Remote employee cannot connect to VPN',
    8, 1, 3, 2, 'ASSIGNED',
    DATE_SUB(@seed_now, INTERVAL 1 HOUR),
    @seed_now,
    DATE_ADD(@seed_now, INTERVAL 7 HOUR),
    NULL, NULL
),

-- Ticket 9
(
    'Software installation request',
    'Employee requires approved software',
    9, NULL, 2, 4, 'OPEN',
    DATE_SUB(@seed_now, INTERVAL 5 HOUR),
    @seed_now,
    DATE_ADD(@seed_now, INTERVAL 43 HOUR),
    NULL, NULL
),

-- Ticket 10
(
    'Malware detected',
    'Antivirus detected suspicious software',
    10, 4, 5, 1, 'RESOLVED',
    DATE_SUB(@seed_now, INTERVAL 10 HOUR),
    DATE_SUB(@seed_now, INTERVAL 7 HOUR),
    DATE_SUB(@seed_now, INTERVAL 6 HOUR),
    DATE_SUB(@seed_now, INTERVAL 7 HOUR),
    NULL
),

-- Ticket 11
(
    'Keyboard malfunction',
    'Several keyboard keys are unresponsive',
    1, 3, 1, 4, 'CLOSED',
    DATE_SUB(@seed_now, INTERVAL 80 HOUR),
    DATE_SUB(@seed_now, INTERVAL 10 HOUR),
    DATE_SUB(@seed_now, INTERVAL 32 HOUR),
    DATE_SUB(@seed_now, INTERVAL 20 HOUR),
    DATE_SUB(@seed_now, INTERVAL 10 HOUR)
),

-- Ticket 12
(
    'Slow internet connection',
    'Internet speed is unusually low',
    2, 1, 3, 3, 'IN_PROGRESS',
    DATE_SUB(@seed_now, INTERVAL 12 HOUR),
    @seed_now,
    DATE_ADD(@seed_now, INTERVAL 12 HOUR),
    NULL, NULL
),

-- Ticket 13
(
    'Operating system update failed',
    'Windows update fails repeatedly',
    3, 2, 2, 3, 'RESOLVED',
    DATE_SUB(@seed_now, INTERVAL 40 HOUR),
    DATE_SUB(@seed_now, INTERVAL 20 HOUR),
    DATE_SUB(@seed_now, INTERVAL 16 HOUR),
    DATE_SUB(@seed_now, INTERVAL 20 HOUR),
    NULL
),

-- Ticket 14
(
    'Account locked',
    'Account locked after failed login attempts',
    4, NULL, 4, 2, 'OPEN',
    DATE_SUB(@seed_now, INTERVAL 9 HOUR),
    @seed_now,
    DATE_SUB(@seed_now, INTERVAL 1 HOUR),
    NULL, NULL
),

-- Ticket 15
(
    'Mouse replacement request',
    'Computer mouse is not functioning',
    5, 3, 1, 4, 'ASSIGNED',
    DATE_SUB(@seed_now, INTERVAL 20 HOUR),
    @seed_now,
    DATE_ADD(@seed_now, INTERVAL 28 HOUR),
    NULL, NULL
),

-- Ticket 16
(
    'File server unavailable',
    'Department cannot access shared files',
    6, 1, 3, 1, 'CLOSED',
    DATE_SUB(@seed_now, INTERVAL 15 HOUR),
    DATE_SUB(@seed_now, INTERVAL 5 HOUR),
    DATE_SUB(@seed_now, INTERVAL 11 HOUR),
    DATE_SUB(@seed_now, INTERVAL 12 HOUR),
    DATE_SUB(@seed_now, INTERVAL 5 HOUR)
),

-- Ticket 17
(
    'General IT assistance',
    'Employee requires technical guidance',
    7, NULL, 6, 4, 'OPEN',
    DATE_SUB(@seed_now, INTERVAL 1 HOUR),
    @seed_now,
    DATE_ADD(@seed_now, INTERVAL 47 HOUR),
    NULL, NULL
),

-- Ticket 18
(
    'Phishing email reported',
    'Employee received suspicious email',
    8, 4, 5, 1, 'IN_PROGRESS',
    DATE_SUB(@seed_now, INTERVAL 2 HOUR),
    @seed_now,
    DATE_ADD(@seed_now, INTERVAL 2 HOUR),
    NULL, NULL
),

-- Ticket 19
(
    'Database application error',
    'Internal application displays errors',
    9, 2, 2, 2, 'RESOLVED',
    DATE_SUB(@seed_now, INTERVAL 20 HOUR),
    DATE_SUB(@seed_now, INTERVAL 8 HOUR),
    DATE_SUB(@seed_now, INTERVAL 12 HOUR),
    DATE_SUB(@seed_now, INTERVAL 8 HOUR),
    NULL
),

-- Ticket 20
(
    'Permission request',
    'Employee requires folder access',
    10, 5, 4, 3, 'ASSIGNED',
    DATE_SUB(@seed_now, INTERVAL 8 HOUR),
    @seed_now,
    DATE_ADD(@seed_now, INTERVAL 16 HOUR),
    NULL, NULL
);


-- =====================================================
-- 6. TICKET HISTORY
-- =====================================================

-- Record ticket creation

INSERT INTO ticket_history
    (ticket_id, old_status, new_status, changed_at, remarks)
SELECT
    ticket_id,
    NULL,
    'OPEN',
    created_at,
    'Ticket created'
FROM tickets;


-- Record technician assignments

INSERT INTO ticket_history
    (ticket_id, old_status, new_status, changed_at, remarks)
SELECT
    ticket_id,
    'OPEN',
    'ASSIGNED',
    DATE_ADD(created_at, INTERVAL 10 MINUTE),
    'Technician assigned'
FROM tickets
WHERE status IN (
    'ASSIGNED',
    'IN_PROGRESS',
    'RESOLVED',
    'CLOSED'
);


-- Record tickets entering progress

INSERT INTO ticket_history
    (ticket_id, old_status, new_status, changed_at, remarks)
SELECT
    ticket_id,
    'ASSIGNED',
    'IN_PROGRESS',
    DATE_ADD(created_at, INTERVAL 20 MINUTE),
    'Technician started working'
FROM tickets
WHERE status IN (
    'IN_PROGRESS',
    'RESOLVED',
    'CLOSED'
);


-- Record ticket resolutions

INSERT INTO ticket_history
    (ticket_id, old_status, new_status, changed_at, remarks)
SELECT
    ticket_id,
    'IN_PROGRESS',
    'RESOLVED',
    resolved_at,
    'Issue resolved'
FROM tickets
WHERE resolved_at IS NOT NULL;


-- Record ticket closures

INSERT INTO ticket_history
    (ticket_id, old_status, new_status, changed_at, remarks)
SELECT
    ticket_id,
    'RESOLVED',
    'CLOSED',
    closed_at,
    'Ticket closed'
FROM tickets
WHERE closed_at IS NOT NULL;


-- Save transaction

COMMIT;


-- =====================================================
-- 7. VERIFY SAMPLE DATA
-- =====================================================

SELECT 'Employees' AS entity, COUNT(*) AS total
FROM employees

UNION ALL

SELECT 'Technicians', COUNT(*)
FROM technicians

UNION ALL

SELECT 'Categories', COUNT(*)
FROM categories

UNION ALL

SELECT 'SLA Policies', COUNT(*)
FROM sla_policies

UNION ALL

SELECT 'Tickets', COUNT(*)
FROM tickets

UNION ALL

SELECT 'Ticket History', COUNT(*)
FROM ticket_history;
