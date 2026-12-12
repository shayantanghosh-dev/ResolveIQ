package com.resolveiq.repository;

import com.resolveiq.model.Technician;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class TechnicianRepository {

    private final JdbcTemplate jdbcTemplate;

    public TechnicianRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Technician> technicianRowMapper =
            (rs, rowNum) -> new Technician(
                    rs.getInt("technician_id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("specialization"),
                    rs.getBoolean("is_active"),
                    rs.getObject(
                            "created_at",
                            LocalDateTime.class
                    )
            );

    public List<Technician> findAll() {

        String sql = """
                SELECT *
                FROM technicians
                ORDER BY name
                """;

        return jdbcTemplate.query(
                sql,
                technicianRowMapper
        );
    }

    public List<Technician> findAllActive() {

        String sql = """
                SELECT *
                FROM technicians
                WHERE is_active = TRUE
                ORDER BY name
                """;

        return jdbcTemplate.query(
                sql,
                technicianRowMapper
        );
    }

    public Optional<Technician> findById(
            Integer technicianId) {

        String sql = """
                SELECT *
                FROM technicians
                WHERE technician_id = ?
                """;

        return jdbcTemplate.query(
                sql,
                technicianRowMapper,
                technicianId
        ).stream().findFirst();
    }
}