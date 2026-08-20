package com.example.app.web;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * CRUD operations for the {@code items} table provisioned by the Flyway
 * migration. Replace or extend this with your own domain model.
 */
@RestController
@RequestMapping("/api/items")
public class ItemsController {

    private static final Logger LOG = LoggerFactory.getLogger(ItemsController.class);

    private final JdbcTemplate jdbc;

    public ItemsController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ── List ─────────────────────────────────────────────────────────────────

    @GetMapping
    public List<Map<String, Object>> list() {
        return jdbc.query(
            "SELECT id, name, created_at FROM items ORDER BY created_at DESC LIMIT 100",
            ItemsController::mapRow
        );
    }

    // ── Get one ──────────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public Map<String, Object> getOne(@PathVariable long id) {
        List<Map<String, Object>> rows = jdbc.query(
            "SELECT id, name, created_at FROM items WHERE id = ?",
            ItemsController::mapRow,
            id
        );
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found: " + id);
        }
        return rows.get(0);
    }

    // ── Create ───────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, String> body) {
        String name = Objects.requireNonNullElse(body.get("name"), "").strip();
        if (name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'name' must not be blank");
        }
        if (name.length() > 255) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "'name' must be 255 characters or fewer"
            );
        }

        Long id = jdbc.queryForObject(
            "INSERT INTO items (name) VALUES (?) RETURNING id",
            Long.class,
            name
        );
        LOG.info("Created item id={} name=\"{}\"", id, name);

        List<Map<String, Object>> rows = jdbc.query(
            "SELECT id, name, created_at FROM items WHERE id = ?",
            ItemsController::mapRow,
            id
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(rows.get(0));
    }

    // ── Delete ───────────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        int deleted = jdbc.update("DELETE FROM items WHERE id = ?", id);
        if (deleted == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found: " + id);
        }
        LOG.info("Deleted item id={}", id);
        return ResponseEntity.noContent().build();
    }

    // ── Mapping ──────────────────────────────────────────────────────────────

    private static Map<String, Object> mapRow(ResultSet rs, int rowNum) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", rs.getLong("id"));
        row.put("name", rs.getString("name"));
        Timestamp ts = rs.getTimestamp("created_at");
        row.put("created_at", ts == null ? null : ts.toInstant().toString());
        return row;
    }
}
