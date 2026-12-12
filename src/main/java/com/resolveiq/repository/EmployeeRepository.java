package com.resolveiq.repository;

import com.resolveiq.model.Employee;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class EmployeeRepository {

    private final JdbcTemplate jdbcTemplate;

    public EmployeeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Employee> employeeRowMapper =
            (rs, rowNum) -> new Employee(
                    rs.getInt("employee_id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("department"),
                    rs.getObject(
                            "created_at",
                            LocalDateTime.class
                    )
            );

    public List<Employee> findAll() {

        String sql = """
                SELECT *
                FROM employees
                ORDER BY name
                """;

        return jdbcTemplate.query(
                sql,
                employeeRowMapper
        );
    }

    public Optional<Employee> findById(Integer employeeId) {

        String sql = """
                SELECT *
                FROM employees
                WHERE employee_id = ?
                """;

        return jdbcTemplate.query(
                sql,
                employeeRowMapper,
                employeeId
        ).stream().findFirst();
    }

    public boolean existsById(Integer employeeId) {

        String sql = """
                SELECT COUNT(*)
                FROM employees
                WHERE employee_id = ?
                """;

        Long count = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                employeeId
        );

        return count != null && count > 0;
    }
}