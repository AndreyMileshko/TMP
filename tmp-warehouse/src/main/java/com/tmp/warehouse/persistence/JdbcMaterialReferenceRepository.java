package com.tmp.warehouse.persistence;

import com.tmp.warehouse.domain.MaterialReference;
import com.tmp.warehouse.domain.MaterialReferenceId;
import com.tmp.warehouse.domain.UnitOfMeasure;
import com.tmp.warehouse.domain.repository.MaterialReferenceRepository;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

/** JDBC adapter for {@code warehouse.material_references}. */
@SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Stores Spring-managed JdbcTemplate and Clock injected by the container.")
public final class JdbcMaterialReferenceRepository implements MaterialReferenceRepository {

    private static final RowMapper<MaterialReference> MATERIAL_MAPPER =
            JdbcMaterialReferenceRepository::mapMaterial;

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public JdbcMaterialReferenceRepository(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public MaterialReference create(MaterialReference material) {
        Objects.requireNonNull(material, "material");
        Instant now = clock.instant();
        jdbcTemplate.update(
                """
                INSERT INTO warehouse.material_references (
                    id, article, name, color, size, unit_of_measure, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                material.id().value(),
                material.article(),
                material.name(),
                material.color(),
                material.size(),
                material.unitOfMeasure(),
                Timestamp.from(now),
                Timestamp.from(now));
        return material;
    }

    @Override
    public Optional<MaterialReference> findById(MaterialReferenceId id) {
        Objects.requireNonNull(id, "id");
        try {
            return Optional.ofNullable(
                    jdbcTemplate.queryForObject(
                            """
                            SELECT id, article, name, color, size, unit_of_measure
                            FROM warehouse.material_references
                            WHERE id = ?
                            """,
                            MATERIAL_MAPPER,
                            id.value()));
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<MaterialReference> findByNaturalKey(
            String article, String color, String size, String unitOfMeasure) {
        Objects.requireNonNull(article, "article");
        String normalizedArticle = article.trim();
        String normalizedColor = color == null ? "" : color.trim();
        String normalizedSize = size == null ? "" : size.trim();
        String normalizedUnit = UnitOfMeasure.normalizeForKey(unitOfMeasure);
        try {
            return Optional.ofNullable(
                    jdbcTemplate.queryForObject(
                            """
                            SELECT id, article, name, color, size, unit_of_measure
                            FROM warehouse.material_references
                            WHERE article = ?
                              AND color = ?
                              AND size = ?
                              AND unit_of_measure = ?
                            """,
                            MATERIAL_MAPPER,
                            normalizedArticle,
                            normalizedColor,
                            normalizedSize,
                            normalizedUnit));
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public List<MaterialReference> findByIds(Collection<MaterialReferenceId> ids) {
        Objects.requireNonNull(ids, "ids");
        if (ids.isEmpty()) {
            return List.of();
        }
        List<MaterialReferenceId> unique = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (unique.isEmpty()) {
            return List.of();
        }
        StringBuilder sql =
                new StringBuilder(
                        """
                        SELECT id, article, name, color, size, unit_of_measure
                        FROM warehouse.material_references
                        WHERE id IN (
                        """);
        List<Object> args = new ArrayList<>();
        for (int i = 0; i < unique.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append("?");
            args.add(unique.get(i).value());
        }
        sql.append(")");
        return jdbcTemplate.query(sql.toString(), MATERIAL_MAPPER, args.toArray());
    }

    @Override
    public List<MaterialReference> findAll() {
        return jdbcTemplate.query(
                """
                SELECT id, article, name, color, size, unit_of_measure
                FROM warehouse.material_references
                ORDER BY article, color, size, unit_of_measure
                """,
                MATERIAL_MAPPER);
    }

    private static MaterialReference mapMaterial(ResultSet rs, int rowNum) throws SQLException {
        return MaterialReference.rehydrate(
                MaterialReferenceId.of(rs.getObject("id", UUID.class)),
                rs.getString("article"),
                rs.getString("name"),
                rs.getString("color"),
                rs.getString("size"),
                rs.getString("unit_of_measure"));
    }
}
