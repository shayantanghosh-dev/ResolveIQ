package com.resolveiq.repository;

import com.resolveiq.enums.Priority;
import com.resolveiq.model.SlaPolicy;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class SlaPolicyRepository {

    private final JdbcTemplate jdbcTemplate;

    public SlaPolicyRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<SlaPolicy> slaPolicyRowMapper =
            (rs, rowNum) -> new SlaPolicy(
                    rs.getInt("sla_policy_id"),
                    Priority.valueOf(
                            rs.getString("priority")
                    ),
                    rs.getInt("resolution_hours")
            );

    public List<SlaPolicy> findAll() {

        String sql = """
                SELECT *
                FROM sla_policies
                ORDER BY sla_policy_id
                """;

        return jdbcTemplate.query(
                sql,
                slaPolicyRowMapper
        );
    }

    public Optional<SlaPolicy> findById(Integer slaPolicyId) {

        String sql = """
                SELECT *
                FROM sla_policies
                WHERE sla_policy_id = ?
                """;

        return jdbcTemplate.query(
                sql,
                slaPolicyRowMapper,
                slaPolicyId
        ).stream().findFirst();
    }

    public Optional<SlaPolicy> findByPriority(
            Priority priority) {

        String sql = """
                SELECT *
                FROM sla_policies
                WHERE priority = ?
                """;

        return jdbcTemplate.query(
                sql,
                slaPolicyRowMapper,
                priority.name()
        ).stream().findFirst();
    }
}