package com.resolveiq.repository;

import com.resolveiq.model.Category;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class CategoryRepository {

    private final JdbcTemplate jdbcTemplate;

    public CategoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Category> categoryRowMapper =
            (rs, rowNum) -> new Category(
                    rs.getInt("category_id"),
                    rs.getString("category_name"),
                    rs.getString("description")
            );

    public List<Category> findAll() {

        String sql = """
                SELECT *
                FROM categories
                ORDER BY category_name
                """;

        return jdbcTemplate.query(
                sql,
                categoryRowMapper
        );
    }

    public Optional<Category> findById(Integer categoryId) {

        String sql = """
                SELECT *
                FROM categories
                WHERE category_id = ?
                """;

        return jdbcTemplate.query(
                sql,
                categoryRowMapper,
                categoryId
        ).stream().findFirst();
    }

    public boolean existsById(Integer categoryId) {

        String sql = """
                SELECT COUNT(*)
                FROM categories
                WHERE category_id = ?
                """;

        Long count = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                categoryId
        );

        return count != null && count > 0;
    }
}