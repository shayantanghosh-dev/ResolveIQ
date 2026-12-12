USE resolveiq;
CREATE TABLE IF NOT EXISTS users (
 user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
 username VARCHAR(100) NOT NULL UNIQUE,
 password_hash VARCHAR(255) NOT NULL,
 role ENUM('ADMIN','TECHNICIAN','EMPLOYEE') NOT NULL,
 employee_id INT UNIQUE, technician_id INT UNIQUE,
 is_active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 FOREIGN KEY(employee_id) REFERENCES employees(employee_id),
 FOREIGN KEY(technician_id) REFERENCES technicians(technician_id),
 CHECK ((role='ADMIN' AND employee_id IS NULL AND technician_id IS NULL) OR (role='EMPLOYEE' AND employee_id IS NOT NULL AND technician_id IS NULL) OR (role='TECHNICIAN' AND technician_id IS NOT NULL AND employee_id IS NULL))
);
-- Run once only; existing history is preserved.
ALTER TABLE ticket_history ADD COLUMN changed_by_user_id BIGINT NULL, ADD FOREIGN KEY (changed_by_user_id) REFERENCES users(user_id);
