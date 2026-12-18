package vn.toan.hotel.common.audit;

import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Làm sạch dữ liệu trước khi ghi vào audit_logs:
 * - bỏ hẳn khóa chứa mật khẩu / token / secret;
 * - che số CCCD, chỉ giữ 4 số cuối (********5678);
 * - che mọi chuỗi 12 chữ số trong giá trị văn bản (có thể che nhầm mã khác dài 12 số: chấp nhận).
 *
 * Snapshot nên là record/Map/DTO, không phải entity JPA (lazy proxy, vòng tham chiếu).
 */
@Component
public class AuditSanitizer {

    private static final Pattern TWELVE_DIGITS = Pattern.compile("(?<!\\d)\\d{12}(?!\\d)");

    private final JsonMapper jsonMapper;

    public AuditSanitizer(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /** Snapshot -> JSON đã làm sạch; null nếu snapshot null. */
    public String toSanitizedJson(Object snapshot) {
        if (snapshot == null) {
            return null;
        }
        Object generic = jsonMapper.convertValue(snapshot, Object.class);
        return jsonMapper.writeValueAsString(sanitize(generic));
    }

    /** Văn bản tự do (vd lý do): che chuỗi 12 chữ số. */
    public String sanitizeText(String text) {
        if (text == null) {
            return null;
        }
        return TWELVE_DIGITS.matcher(text).replaceAll(m -> mask(m.group()));
    }

    /** Chỉ giữ 4 ký tự cuối; chuỗi dưới 4 ký tự thì toàn dấu *. */
    static String mask(String value) {
        int length = value.length();
        if (length < 4) {
            return "*".repeat(length);
        }
        return "*".repeat(length - 4) + value.substring(length - 4);
    }

    private Object sanitize(Object node) {
        if (node instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                String normalized = normalize(key);
                if (isSecretKey(normalized)) {
                    continue;
                }
                Object value = entry.getValue();
                if (isIdNumberKey(normalized) && value != null && !(value instanceof Map) && !(value instanceof List)) {
                    result.put(key, mask(String.valueOf(value)));
                } else {
                    result.put(key, sanitize(value));
                }
            }
            return result;
        }
        if (node instanceof List<?> list) {
            List<Object> result = new ArrayList<>(list.size());
            for (Object item : list) {
                result.add(sanitize(item));
            }
            return result;
        }
        if (node instanceof String text) {
            return sanitizeText(text);
        }
        return node;
    }

    private static String normalize(String key) {
        return key.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
    }

    private static boolean isSecretKey(String normalized) {
        return normalized.contains("password")
                || normalized.contains("token")
                || normalized.contains("secret")
                || normalized.equals("authorization");
    }

    private static boolean isIdNumberKey(String normalized) {
        return normalized.contains("cccd") || normalized.equals("idnumber");
    }
}
