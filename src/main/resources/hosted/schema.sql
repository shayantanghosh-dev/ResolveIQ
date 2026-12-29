-- Isolated H2 database for the hosted portfolio demonstration.
CREATE TABLE employees (

    employee_id INT AUTO_INCREMENT PRIMARY KEY,

    name VARCHAR(100) NOT NULL,

    email VARCHAR(150) NOT NULL UNIQUE,

    department VARCHAR(100) NOT NULL,

    created_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP

);

CREATE TABLE technicians (

    technician_id INT AUTO_INCREMENT PRIMARY KEY,

    name VARCHAR(100) NOT NULL,

    email VARCHAR(150) NOT NULL UNIQUE,

    specialization VARCHAR(100) NOT NULL,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP

);

CREATE TABLE categories (

    category_id INT AUTO_INCREMENT PRIMARY KEY,

    category_name VARCHAR(100) NOT NULL UNIQUE,

    description VARCHAR(255)

);

CREATE TABLE sla_policies (

    sla_policy_id INT AUTO_INCREMENT PRIMARY KEY,

    priority VARCHAR(32) NOT NULL UNIQUE,

    resolution_hours INT NOT NULL,

    CONSTRAINT chk_priority CHECK (priority IN ('CRITICAL','HIGH','MEDIUM','LOW')),
    CONSTRAINT chk_resolution_hours
        CHECK (resolution_hours > 0)

);

CREATE TABLE tickets (

    ticket_id BIGINT AUTO_INCREMENT PRIMARY KEY,

    title VARCHAR(200) NOT NULL,

    description TEXT NOT NULL,

    employee_id INT NOT NULL,

    technician_id INT DEFAULT NULL,

    category_id INT NOT NULL,

    sla_policy_id INT NOT NULL,

    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',

    created_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ,

    sla_deadline DATETIME NOT NULL,

    resolved_at DATETIME DEFAULT NULL,

    closed_at DATETIME DEFAULT NULL,

    CONSTRAINT fk_ticket_employee
        FOREIGN KEY (employee_id)
        REFERENCES employees(employee_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_ticket_technician
        FOREIGN KEY (technician_id)
        REFERENCES technicians(technician_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_ticket_category
        FOREIGN KEY (category_id)
        REFERENCES categories(category_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_ticket_sla
        FOREIGN KEY (sla_policy_id)
        REFERENCES sla_policies(sla_policy_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_ticket_status CHECK (status IN ('OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED')),
    CONSTRAINT chk_ticket_assignment
        CHECK (
            status = 'OPEN'
            OR technician_id IS NOT NULL
        ),

    CONSTRAINT chk_sla_deadline
        CHECK (sla_deadline > created_at)

);

CREATE TABLE ticket_history (

    history_id BIGINT AUTO_INCREMENT PRIMARY KEY,

    ticket_id BIGINT NOT NULL,

    old_status VARCHAR(32) DEFAULT NULL,

    new_status VARCHAR(32) NOT NULL,

    changed_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    remarks VARCHAR(500),

    CONSTRAINT chk_history_old CHECK (old_status IN ('OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED')),
    CONSTRAINT chk_history_new CHECK (new_status IN ('OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED')),
    CONSTRAINT fk_history_ticket
        FOREIGN KEY (ticket_id)
        REFERENCES tickets(ticket_id)
        ON DELETE RESTRICT

);

CREATE INDEX idx_ticket_status
ON tickets(status);

CREATE INDEX idx_ticket_created_at
ON tickets(created_at);

CREATE INDEX idx_ticket_sla_deadline
ON tickets(sla_deadline);

CREATE INDEX idx_ticket_status_deadline
ON tickets(status, sla_deadline);

CREATE INDEX idx_history_ticket_changed
ON ticket_history(ticket_id, changed_at);



CREATE TABLE IF NOT EXISTS users (
 user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
 username VARCHAR(100) NOT NULL UNIQUE,
 password_hash VARCHAR(255) NOT NULL,
 role VARCHAR(32) NOT NULL,
 employee_id INT UNIQUE, technician_id INT UNIQUE,
 is_active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(employee_id) REFERENCES employees(employee_id),
 FOREIGN KEY(technician_id) REFERENCES technicians(technician_id),
 CHECK ((role='ADMIN' AND employee_id IS NULL AND technician_id IS NULL) OR (role='EMPLOYEE' AND employee_id IS NOT NULL AND technician_id IS NULL) OR (role='TECHNICIAN' AND technician_id IS NOT NULL AND employee_id IS NULL))
);
-- Run once only; existing history is preserved.
ALTER TABLE ticket_history ADD COLUMN changed_by_user_id BIGINT;
ALTER TABLE ticket_history ADD CONSTRAINT fk_history_actor FOREIGN KEY (changed_by_user_id) REFERENCES users(user_id);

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


