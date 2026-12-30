-- Immutable baseline. Existing tables are preserved; run schema verification afterward.
CREATE TABLE IF NOT EXISTS employees (

    employee_id INT AUTO_INCREMENT PRIMARY KEY,

    name VARCHAR(100) NOT NULL,

    email VARCHAR(150) NOT NULL UNIQUE,

    department VARCHAR(100) NOT NULL,

    created_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP

);

CREATE TABLE IF NOT EXISTS technicians (

    technician_id INT AUTO_INCREMENT PRIMARY KEY,

    name VARCHAR(100) NOT NULL,

    email VARCHAR(150) NOT NULL UNIQUE,

    specialization VARCHAR(100) NOT NULL,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP

);

CREATE TABLE IF NOT EXISTS categories (

    category_id INT AUTO_INCREMENT PRIMARY KEY,

    category_name VARCHAR(100) NOT NULL UNIQUE,

    description VARCHAR(255)

);

CREATE TABLE IF NOT EXISTS sla_policies (

    sla_policy_id INT AUTO_INCREMENT PRIMARY KEY,

    priority ENUM(
        'CRITICAL',
        'HIGH',
        'MEDIUM',
        'LOW'
    ) NOT NULL UNIQUE,

    resolution_hours INT NOT NULL,

    CONSTRAINT chk_resolution_hours
        CHECK (resolution_hours > 0)

);

CREATE TABLE IF NOT EXISTS tickets (

    ticket_id BIGINT AUTO_INCREMENT PRIMARY KEY,

    title VARCHAR(200) NOT NULL,

    description TEXT NOT NULL,

    employee_id INT NOT NULL,

    technician_id INT DEFAULT NULL,

    category_id INT NOT NULL,

    sla_policy_id INT NOT NULL,

    status ENUM(
        'OPEN',
        'ASSIGNED',
        'IN_PROGRESS',
        'RESOLVED',
        'CLOSED'
    ) NOT NULL DEFAULT 'OPEN',

    created_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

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

    CONSTRAINT chk_ticket_assignment
        CHECK (
            status = 'OPEN'
            OR technician_id IS NOT NULL
        ),

    CONSTRAINT chk_sla_deadline
        CHECK (sla_deadline > created_at)

);

CREATE TABLE IF NOT EXISTS ticket_history (

    history_id BIGINT AUTO_INCREMENT PRIMARY KEY,

    ticket_id BIGINT NOT NULL,

    old_status ENUM(
        'OPEN',
        'ASSIGNED',
        'IN_PROGRESS',
        'RESOLVED',
        'CLOSED'
    ) DEFAULT NULL,

    new_status ENUM(
        'OPEN',
        'ASSIGNED',
        'IN_PROGRESS',
        'RESOLVED',
        'CLOSED'
    ) NOT NULL,

    changed_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    remarks VARCHAR(500),

    CONSTRAINT fk_history_ticket
        FOREIGN KEY (ticket_id)
        REFERENCES tickets(ticket_id)
        ON DELETE RESTRICT

);
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='tickets' AND index_name='idx_ticket_status'), 'SELECT 1', 'CREATE INDEX idx_ticket_status ON tickets(status)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='tickets' AND index_name='idx_ticket_created_at'), 'SELECT 1', 'CREATE INDEX idx_ticket_created_at ON tickets(created_at)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='tickets' AND index_name='idx_ticket_sla_deadline'), 'SELECT 1', 'CREATE INDEX idx_ticket_sla_deadline ON tickets(sla_deadline)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='tickets' AND index_name='idx_ticket_status_deadline'), 'SELECT 1', 'CREATE INDEX idx_ticket_status_deadline ON tickets(status, sla_deadline)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='ticket_history' AND index_name='idx_history_ticket_changed'), 'SELECT 1', 'CREATE INDEX idx_history_ticket_changed ON ticket_history(ticket_id, changed_at)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
