package vn.toan.hotel.common.audit;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuditSanitizerTest {

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final AuditSanitizer sanitizer = new AuditSanitizer(mapper);

    private JsonNode sanitized(Object snapshot) {
        return mapper.readTree(sanitizer.toSanitizedJson(snapshot));
    }

    @Test
    void masksIdNumberKeepingLastFourDigits() {
        JsonNode json = sanitized(Map.of("idNumber", "001234565678"));

        assertThat(json.get("idNumber").asString()).isEqualTo("********5678");
    }

    @Test
    void masksShortValuesCompletely() {
        assertThat(AuditSanitizer.mask("")).isEmpty();
        assertThat(AuditSanitizer.mask("1")).isEqualTo("*");
        assertThat(AuditSanitizer.mask("123")).isEqualTo("***");
    }

    @Test
    void keepsLastFourWhenLengthIsExactlyFour() {
        assertThat(AuditSanitizer.mask("1234")).isEqualTo("1234");
        assertThat(AuditSanitizer.mask("12345")).isEqualTo("*2345");
    }

    @Test
    void masksNumericIdNumberToo() {
        JsonNode json = sanitized(Map.of("cccd", 1234567890123L));

        assertThat(json.get("cccd").asString()).isEqualTo("*********0123");
    }

    @Test
    void keyMatchingIgnoresCaseUnderscoreAndDash() {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("ID_NUMBER", "001234565678");
        snapshot.put("so-cccd", "001234569999");
        snapshot.put("soCCCD", "001234561111");

        JsonNode json = sanitized(snapshot);

        assertThat(json.get("ID_NUMBER").asString()).isEqualTo("********5678");
        assertThat(json.get("so-cccd").asString()).isEqualTo("********9999");
        assertThat(json.get("soCCCD").asString()).isEqualTo("********1111");
    }

    @Test
    void dropsPasswordAndTokenKeysEntirely() {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("fullName", "Nguyen Van A");
        snapshot.put("password", "Correct-Horse-9");
        snapshot.put("passwordHash", "$2a$10$abc");
        snapshot.put("accessToken", "eyJ.abc.def");
        snapshot.put("refresh_token", "r-123");
        snapshot.put("clientSecret", "s3cr3t");
        snapshot.put("Authorization", "Bearer xyz");

        String json = sanitizer.toSanitizedJson(snapshot);

        assertThat(mapper.readTree(json).propertyNames()).containsExactly("fullName");
        assertThat(json).doesNotContain("Correct-Horse-9", "$2a$10$abc", "eyJ.abc.def", "r-123", "s3cr3t", "xyz");
    }

    @Test
    void sanitizesNestedObjectsAndArrays() {
        Map<String, Object> guest = Map.of("name", "A", "idNumber", "001234565678", "password", "x");
        Map<String, Object> snapshot = Map.of("guests", List.of(guest), "meta", Map.of("deep", Map.of("cccd", "999988887777")));

        JsonNode json = sanitized(snapshot);

        JsonNode first = json.get("guests").get(0);
        assertThat(first.get("idNumber").asString()).isEqualTo("********5678");
        assertThat(first.has("password")).isFalse();
        assertThat(json.get("meta").get("deep").get("cccd").asString()).isEqualTo("********7777");
    }

    @Test
    void masksTwelveDigitSequencesInFreeText() {
        Map<String, Object> snapshot = Map.of("note", "khach xuat trinh 001234565678 luc 8h");

        JsonNode json = sanitized(snapshot);

        assertThat(json.get("note").asString()).isEqualTo("khach xuat trinh ********5678 luc 8h");
        assertThat(sanitizer.sanitizeText("CCCD 001234565678.")).isEqualTo("CCCD ********5678.");
    }

    @Test
    void doesNotMaskLongerOrShorterDigitRuns() {
        assertThat(sanitizer.sanitizeText("so 12345678901 va 1234567890123")).isEqualTo("so 12345678901 va 1234567890123");
    }

    @Test
    void digitRunsLongerThanTwelveAreNotMaskedBecauseOfTheBoundary() {
        String thirteen = "1234567890123";
        String sixteen = "1234567890123456";
        String twentyFive = "1".repeat(25);

        assertThat(sanitizer.sanitizeText(thirteen)).isEqualTo(thirteen);
        assertThat(sanitizer.sanitizeText("ma " + sixteen + " het")).isEqualTo("ma " + sixteen + " het");
        assertThat(sanitizer.sanitizeText(twentyFive)).isEqualTo(twentyFive);
        // Cũng đúng trong JSON snapshot, không chỉ trong sanitizeText.
        assertThat(sanitized(Map.of("note", thirteen)).get("note").asString()).isEqualTo(thirteen);
        // Đúng 12 số thì che, kể cả khi dính chữ hai bên (không có chữ số liền kề).
        assertThat(sanitizer.sanitizeText("ID001234565678x")).isEqualTo("ID********5678x");
    }

    @Test
    void handlesNullsAndNonSecretValues() {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("idNumber", null);
        snapshot.put("price", 250000);

        JsonNode json = sanitized(snapshot);

        assertThat(json.get("idNumber").isNull()).isTrue();
        assertThat(json.get("price").asInt()).isEqualTo(250000);
        assertThat(sanitizer.toSanitizedJson(null)).isNull();
        assertThat(sanitizer.sanitizeText(null)).isNull();
    }

    @Test
    void sanitizesRecordSnapshots() {
        record GuestSnapshot(String fullName, String idNumber, String password) {
        }

        JsonNode json = sanitized(new GuestSnapshot("A", "001234565678", "pw"));

        assertThat(json.get("idNumber").asString()).isEqualTo("********5678");
        assertThat(json.has("password")).isFalse();
        assertThat(json.get("fullName").asString()).isEqualTo("A");
    }
}
