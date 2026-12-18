package vn.toan.hotel.common.audit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.toan.hotel.AbstractIntegrationTest;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** @Auditable đi qua proxy thật, transaction thật, MySQL thật. */
class AuditAspectIntegrationTest extends AbstractIntegrationTest {


    @Autowired
    AuditProbeService probe;
    @Autowired
    JsonMapper jsonMapper;

    private long hotelId;
    private long userId;
    private String email;
    private String originalName; // createHotel() gắn thêm số thứ tự vào tên

    @BeforeEach
    void setUp() {
        hotelId = createHotel("Ten Goc");
        originalName = hotelName();
        email = uniqueEmail();
        long accountId = createAccount(email, null, PASSWORD, "ACTIVE");
        userId = createUser(hotelId, accountId, "ACTIVE", "OWNER");
        AuditServiceIntegrationTest.loginAs(userId, hotelId, List.of("OWNER"));
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    private int auditRows() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs WHERE hotel_id = ?", Integer.class, hotelId);
    }

    /** Hậu tố ngắn (8 ký tự hex kèm chữ): không bao giờ thành một dãy 12 chữ số để AuditSanitizer che nhầm. */
    private static String shortId() {
        return java.util.UUID.randomUUID().toString().substring(0, 8);
    }

    private String hotelName() {
        return jdbc.queryForObject("SELECT name FROM hotels WHERE id = ?", String.class, hotelId);
    }

    @Test
    void successfulOperationWritesExactlyOneRowWithBeforeAfterAndReason() {
        String newName = "Ten Moi";

        probe.renameHotel(hotelId, newName, "doi thuong hieu");

        assertThat(hotelName()).isEqualTo(newName);
        assertThat(auditRows()).isEqualTo(1);
        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM audit_logs WHERE hotel_id = ?", hotelId);
        assertThat(((Number) row.get("actor_id")).longValue()).isEqualTo(userId);
        assertThat(row.get("actor_roles")).isEqualTo("OWNER");
        assertThat(row.get("action")).isEqualTo("RENAME_HOTEL");
        assertThat(row.get("entity_type")).isEqualTo("HOTEL");
        assertThat(((Number) row.get("entity_id")).longValue()).isEqualTo(hotelId);
        assertThat(row.get("reason")).isEqualTo("doi thuong hieu");
        // before lấy TRƯỚC khi sửa, after lấy SAU khi sửa.
        assertThat(jsonMapper.readTree((String) row.get("before_json")).get("name").asString()).isEqualTo(originalName);
        assertThat(jsonMapper.readTree((String) row.get("after_json")).get("name").asString()).isEqualTo(newName);
    }

    @Test
    void aspectRunsInsideTheTransaction() {
        // Nếu aspect chạy NGOÀI transaction thì kiểm tra tx ném IllegalStateException (hoặc record() ném
        // IllegalTransactionStateException). Chạy được và có đúng 1 dòng nghĩa là order đang đúng.
        probe.renameHotel(hotelId, "Ten Moi", null);

        assertThat(auditRows()).isEqualTo(1);
    }

    @Test
    void runtimeExceptionRollsBackBusinessChangeAndWritesNoRow() {
        assertThatThrownBy(() -> probe.renameThenFail(hotelId, "Khong Duoc Luu"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("loi nghiep vu");

        assertThat(hotelName()).isEqualTo(originalName);
        assertThat(auditRows()).isZero();
    }

    @Test
    void checkedExceptionWithoutRollbackForStillRollsBackAndWritesNoRow() {
        assertThatThrownBy(() -> probe.renameThenFailChecked(hotelId, "Khong Duoc Luu"))
                .isInstanceOf(IOException.class)
                .hasMessage("loi kiem tra");

        assertThat(hotelName()).isEqualTo(originalName);
        assertThat(auditRows()).isZero();
    }

    @Test
    void withoutTransactionalIsRejectedAndBusinessCodeDoesNotRun() {
        assertThatThrownBy(() -> probe.renameWithoutTransaction(hotelId, "Khong Duoc Luu"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("@Auditable bắt buộc chạy trong @Transactional");

        assertThat(hotelName()).isEqualTo(originalName);
        assertThat(auditRows()).isZero();
    }

    @Test
    void readOnlyTransactionIsRejected() {
        assertThatThrownBy(() -> probe.renameInReadOnlyTransaction(hotelId, "Khong Duoc Luu"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("@Auditable không dùng với readOnly");

        assertThat(hotelName()).isEqualTo(originalName);
        assertThat(auditRows()).isZero();
    }

    @Test
    void auditWriteFailureRollsBackTheBusinessChange() {
        AuditServiceIntegrationTest.loginAs(987_654_321L, hotelId, List.of("OWNER")); // actor_id không tồn tại -> FK lỗi

        assertThatThrownBy(() -> probe.renameHotel(hotelId, "Khong Duoc Luu", null))
                .isInstanceOf(DataAccessException.class);

        assertThat(hotelName()).isEqualTo(originalName);
        assertThat(auditRows()).isZero();
    }

    @Test
    void entityIdCanComeFromTheReturnedValue() {
        String name = "Khach San Moi " + shortId();
        Long createdId = null;
        try {
            Map<String, Object> created = probe.createHotel(name);
            createdId = ((Number) created.get("id")).longValue();

            Map<String, Object> row = jdbc.queryForMap(
                    "SELECT * FROM audit_logs WHERE hotel_id = ? AND action = 'CREATE_HOTEL'", hotelId);
            assertThat(((Number) row.get("entity_id")).longValue()).isEqualTo(createdId);
            assertThat(row.get("before_json")).isNull();
            assertThat(jsonMapper.readTree((String) row.get("after_json")).get("name").asString()).isEqualTo(name);
        } finally {
            jdbc.update("DELETE FROM audit_logs WHERE hotel_id = ?", hotelId); // phải xóa trước khi xóa hotel
            jdbc.update("DELETE FROM hotels WHERE name = ?", name);
        }
    }

    @Test
    void idNumberIsMaskedAndPasswordDroppedEndToEnd() {
        String idNumber = "001234565678";

        probe.viewGuest(77L, idNumber, "doi chieu giay to " + idNumber);

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM audit_logs WHERE hotel_id = ?", hotelId);
        JsonNode after = jsonMapper.readTree((String) row.get("after_json"));
        assertThat(after.get("idNumber").asString()).isEqualTo("********5678");
        assertThat(after.has("password")).isFalse();
        assertThat(row.get("reason")).isEqualTo("doi chieu giay to ********5678");
        assertThat(String.valueOf(row.values())).doesNotContain(idNumber, "Correct-Horse-9");
    }

    @Test
    void httpRequestRecordsActorHotelRolesAndRemoteIpFromJwt() throws Exception {
        SecurityContextHolder.clearContext(); // đi bằng token thật qua filter chain, không dùng context dựng sẵn
        String token = accessToken(email, PASSWORD, hotelId);

        mockMvc.perform(post("/api/test/audit/rename")
                        .param("name", "Ten Qua HTTP")
                        .param("reason", "kiem tra ip")
                        .header("Authorization", "Bearer " + token)
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.9");
                            return request;
                        }))
                .andExpect(status().isOk());

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM audit_logs WHERE hotel_id = ?", hotelId);
        assertThat(((Number) row.get("actor_id")).longValue()).isEqualTo(userId);
        assertThat(row.get("actor_roles")).isEqualTo("OWNER");
        assertThat(row.get("ip")).isEqualTo("203.0.113.9");
        assertThat(row.get("reason")).isEqualTo("kiem tra ip");
        assertThat(hotelName()).isEqualTo("Ten Qua HTTP");
    }

    @Test
    void knownLimitation_selfInvocationSkipsAudit() {
        // Giới hạn đã biết của AOP dựa trên proxy (xem TransactionalProxyTest): gọi @Auditable trong cùng class
        // không qua aspect. Gắn @Auditable ở method được gọi từ BÊN NGOÀI bean.
        probe.callAuditedInternally(hotelId, "Ten Moi");

        assertThat(auditRows()).isZero();
    }
}
