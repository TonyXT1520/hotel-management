package vn.toan.hotel.common.error;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

import java.math.BigDecimal;
import java.sql.SQLException;

@RestController
@RequestMapping("/api/test/errors")
public class ErrorProbeController {
    @GetMapping("/not-found")
    public void notFound() {
        throw new ResourceNotFoundException("Phòng", 5);
    }

    @GetMapping("/boom")
    public void boom() {
        throw new IllegalStateException("bi-mat-123");
    }

    record RoomProbeRequest(
        @NotBlank String code,
        @Email String email,
        @PositiveOrZero BigDecimal price) {}

    @PostMapping("/body")
    void body(@Valid @RequestBody RoomProbeRequest req) { }

    @GetMapping("/param")
    void param(@RequestParam @Min(1) int floor) { }

    @GetMapping("/return-value")
    @Min(value = 1, message = "bi-mat-return-value")
    public int returnValue() {
        return 0;
    }

    @GetMapping("/conflict")
    void conflict() {
        throw new ConflictException("Mã phòng 101 đã tồn tại");
    }

    @GetMapping("/optimistic-lock")
    void optimisticLock() {
        throw new ObjectOptimisticLockingFailureException(
            "Room", 101L
        );
    }

    @GetMapping("/duplicate")
    @Transactional
    public void duplicate() {

        String email = "dup-" + UUID.randomUUID() + "@example.com";

        String sql = """
            INSERT INTO accounts (email, password_hash, status)
            VALUES (?, ?, ?)
            """;

        jdbcTemplate.update(sql, email, "test-hash", "ACTIVE");

        jdbcTemplate.update(sql, email, "test-hash", "ACTIVE");
    }

    private final JdbcTemplate jdbcTemplate;

    public ErrorProbeController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/fk-violation")
    void fkViolation() {

        SQLException sqlEx = new SQLException(
            "Cannot add or update a child row: "
                + "a foreign key constraint fails "
                + "(CONSTRAINT `fk_users_hotel`)",
            "23000",
            1452
        );

        throw new DataIntegrityViolationException(
            "Could not execute statement",
            sqlEx
        );
    }

    @GetMapping("/owner-only")
    @PreAuthorize("hasRole('OWNER')")
    public String ownerOnly() {
        return "ok";
    }
}
