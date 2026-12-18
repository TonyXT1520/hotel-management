package vn.toan.hotel.common.audit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.toan.hotel.AbstractIntegrationTest;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    AuditService auditService;
    @Autowired
    PlatformTransactionManager transactionManager;
    @Autowired
    JsonMapper jsonMapper;

    private TransactionTemplate tx;
    private long hotelId;
    private long userId;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
        hotelId = createHotel("Audit Hotel");
        long accountId = createAccount(uniqueEmail(), null, PASSWORD, "ACTIVE");
        userId = createUser(hotelId, accountId, "ACTIVE", "OWNER", "MANAGER");
        loginAs(userId, hotelId, List.of("MANAGER", "OWNER"));
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    static void loginAs(long userId, long hotelId, List<String> roles) {
        Jwt jwt = Jwt.withTokenValue("token-gia")
                .header("alg", "HS256")
                .subject(String.valueOf(userId))
                .claim("hotel_id", hotelId)
                .claim("roles", roles)
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    private int auditRows(long forHotel) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs WHERE hotel_id = ?", Integer.class, forHotel);
    }

    @Test
    void recordInsideTransactionWritesExactlyOneRowFromJwtAndEntry() {
        Instant before = Instant.now();

        tx.executeWithoutResult(status -> auditService.record(new AuditEntry(
                "UPDATE_PRICE", "RATE_PLAN", 55L,
                Map.of("price", 300000), Map.of("price", 250000), "khach quen")));

        assertThat(auditRows(hotelId)).isEqualTo(1);
        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM audit_logs WHERE hotel_id = ?", hotelId);
        assertThat(((Number) row.get("actor_id")).longValue()).isEqualTo(userId);
        assertThat(row.get("actor_roles")).isEqualTo("MANAGER,OWNER");
        assertThat(row.get("action")).isEqualTo("UPDATE_PRICE");
        assertThat(row.get("entity_type")).isEqualTo("RATE_PLAN");
        assertThat(((Number) row.get("entity_id")).longValue()).isEqualTo(55L);
        assertThat(row.get("reason")).isEqualTo("khach quen");
        // @SpringBootTest (web MOCK) gắn sẵn MockHttpServletRequest vào RequestContextHolder: remoteAddr mặc định.
        assertThat(row.get("ip")).isEqualTo("127.0.0.1");
        assertThat(jsonMapper.readTree((String) row.get("before_json")).get("price").asInt()).isEqualTo(300000);
        assertThat(jsonMapper.readTree((String) row.get("after_json")).get("price").asInt()).isEqualTo(250000);

        // created_at lưu UTC (connectionTimeZone=UTC + Hibernate time_zone=UTC): xấp xỉ "bây giờ".
        Instant createdAt = ((LocalDateTime) row.get("created_at")).toInstant(ZoneOffset.UTC);
        assertThat(Duration.between(before, createdAt).abs()).isLessThan(Duration.ofMinutes(1));
    }

    @Test
    void recordOutsideTransactionThrowsAndWritesNothing() {
        assertThatThrownBy(() -> auditService.record(new AuditEntry("X", "T", 1L, null, null, null)))
                .isInstanceOf(IllegalTransactionStateException.class);

        assertThat(auditRows(hotelId)).isZero();
    }

    @Test
    void recordFailureRollsBackTheBusinessChangeToo() {
        String marker = "audit-rollback-" + java.util.UUID.randomUUID().toString().substring(0, 8);
        long ghostUser = 987_654_321L; // không có trong users -> vi phạm FK actor_id
        loginAs(ghostUser, hotelId, List.of("OWNER"));

        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            jdbc.update("INSERT INTO hotels (name) VALUES (?)", marker); // thao tác nghiệp vụ
            auditService.record(new AuditEntry("CREATE_HOTEL", "HOTEL", 1L, null, null, null));
        })).isInstanceOf(DataAccessException.class);

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM hotels WHERE name = ?", Integer.class, marker)).isZero();
        assertThat(auditRows(hotelId)).isZero();
    }

    @Test
    void idNumberInBeforeAfterIsMaskedInTable() {
        String idNumber = "001234565678";

        tx.executeWithoutResult(status -> auditService.record(new AuditEntry(
                "VIEW_GUEST_ID", "GUEST", 9L,
                null, Map.of("fullName", "A", "idNumber", idNumber), "doi chieu " + idNumber)));

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM audit_logs WHERE hotel_id = ?", hotelId);
        JsonNode after = jsonMapper.readTree((String) row.get("after_json"));
        assertThat(after.get("idNumber").asString()).isEqualTo("********5678");
        assertThat(row.get("before_json")).isNull();
        assertThat(row.get("reason")).isEqualTo("doi chieu ********5678");
        String everything = String.valueOf(row.values());
        assertThat(everything).doesNotContain(idNumber);
    }

    @Test
    void passwordAndTokenNeverReachTheTable() {
        tx.executeWithoutResult(status -> auditService.record(new AuditEntry(
                "UPDATE_USER", "USER", 3L,
                Map.of("fullName", "A", "passwordHash", "$2a$10$abcdef"),
                Map.of("fullName", "B", "accessToken", "eyJ.tok.en", "password", "Correct-Horse-9"), null)));

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM audit_logs WHERE hotel_id = ?", hotelId);
        String everything = String.valueOf(row.values());
        assertThat(everything).doesNotContain("$2a$10$abcdef", "eyJ.tok.en", "Correct-Horse-9");
        assertThat(jsonMapper.readTree((String) row.get("after_json")).get("fullName").asString()).isEqualTo("B");
    }

    @Test
    void idNumberStraddlingTheTruncationPointLeavesNoOriginalDigitsInReason() {
        // CCCD chiếm vị trí 194..205, bị cắt ở 200. Sanitize TRƯỚC khi cắt nên phần còn lại chỉ là dấu *.
        String idNumber = "001234565678";
        String reason = "a".repeat(194) + idNumber + "-het";

        tx.executeWithoutResult(status -> auditService.record(new AuditEntry("X", "T", 1L, null, null, reason)));

        String stored = jdbc.queryForObject("SELECT reason FROM audit_logs WHERE hotel_id = ?", String.class, hotelId);
        assertThat(stored).hasSize(AuditService.MAX_REASON_LENGTH);
        assertThat(stored).matches("a{194}\\*{6}");
        assertThat(stored).doesNotContain("0012", "1234", "5678");
    }

    @Test
    void longReasonIsTruncatedToColumnLength() {
        tx.executeWithoutResult(status -> auditService.record(new AuditEntry(
                "X", "T", 1L, null, null, "a".repeat(500))));

        String reason = jdbc.queryForObject("SELECT reason FROM audit_logs WHERE hotel_id = ?", String.class, hotelId);
        assertThat(reason).hasSize(AuditService.MAX_REASON_LENGTH);
    }
}
