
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

SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='ticket_history' AND column_name='changed_by_user_id'), 'SELECT 1', 'ALTER TABLE ticket_history ADD COLUMN changed_by_user_id BIGINT NULL');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.key_column_usage WHERE table_schema=DATABASE() AND table_name='ticket_history' AND column_name='changed_by_user_id' AND referenced_table_name='users' AND referenced_column_name='user_id'), 'SELECT 1', 'ALTER TABLE ticket_history ADD FOREIGN KEY (changed_by_user_id) REFERENCES users(user_id)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
