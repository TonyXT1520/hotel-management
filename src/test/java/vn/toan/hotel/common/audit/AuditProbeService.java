package vn.toan.hotel.common.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CHỈ nằm trong src/test: service giả để kiểm thử @Auditable. "Nghiệp vụ" là đổi tên một khách sạn.
 * Cố ý KHÔNG đặt rollbackFor ở các method để chứng minh aspect tự đánh dấu rollback.
 */
@Service
public class AuditProbeService {

    private final JdbcTemplate jdbc;

    public AuditProbeService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Snapshot "trước khi sửa" lấy bằng bean khác, đúng cách đề xuất cho @Auditable.before. */
    @Component("auditProbeSnapshots")
    public static class Snapshots {
        private final JdbcTemplate jdbc;

        Snapshots(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
        }

        public Map<String, Object> hotel(long hotelId) {
            Map<String, Object> snapshot = new LinkedHashMap<>();
            snapshot.put("name", jdbc.queryForObject("SELECT name FROM hotels WHERE id = ?", String.class, hotelId));
            return snapshot;
        }
    }

    private void rename(long hotelId, String name) {
        jdbc.update("UPDATE hotels SET name = ? WHERE id = ?", name, hotelId);
    }

    @Transactional
    @Auditable(action = "RENAME_HOTEL", entityType = "HOTEL", entityId = "#hotelId",
            before = "@auditProbeSnapshots.hotel(#hotelId)", after = "@auditProbeSnapshots.hotel(#hotelId)",
            reason = "#reason")
    public void renameHotel(long hotelId, String name, String reason) {
        rename(hotelId, name);
    }

    /** entityId lấy từ kết quả trả về (thao tác tạo mới). */
    @Transactional
    @Auditable(action = "CREATE_HOTEL", entityType = "HOTEL", entityId = "#result['id']", after = "#result")
    public Map<String, Object> createHotel(String name) {
        jdbc.update("INSERT INTO hotels (name) VALUES (?)", name);
        Long id = jdbc.queryForObject("SELECT id FROM hotels WHERE name = ?", Long.class, name);
        Map<String, Object> created = new LinkedHashMap<>();
        created.put("id", id);
        created.put("name", name);
        return created;
    }

    @Transactional
    @Auditable(action = "RENAME_HOTEL", entityType = "HOTEL", entityId = "#hotelId")
    public Map<String, Object> renameThenFail(long hotelId, String name) {
        rename(hotelId, name);
        throw new IllegalArgumentException("loi nghiep vu");
    }

    /** Checked exception, KHÔNG có rollbackFor: Spring mặc định sẽ COMMIT; aspect phải ép rollback. */
    @Transactional
    @Auditable(action = "RENAME_HOTEL", entityType = "HOTEL", entityId = "#hotelId")
    public void renameThenFailChecked(long hotelId, String name) throws IOException {
        rename(hotelId, name);
        throw new IOException("loi kiem tra");
    }

    /** Thiếu @Transactional: aspect phải từ chối và KHÔNG chạy nghiệp vụ. */
    @Auditable(action = "RENAME_HOTEL", entityType = "HOTEL", entityId = "#hotelId")
    public void renameWithoutTransaction(long hotelId, String name) {
        rename(hotelId, name);
    }

    @Transactional(readOnly = true)
    @Auditable(action = "RENAME_HOTEL", entityType = "HOTEL", entityId = "#hotelId")
    public void renameInReadOnlyTransaction(long hotelId, String name) {
        rename(hotelId, name);
    }

    @Transactional
    @Auditable(action = "VIEW_GUEST_ID", entityType = "GUEST", entityId = "#guestId",
            after = "#result", reason = "#reason")
    public Map<String, Object> viewGuest(long guestId, String idNumber, String reason) {
        Map<String, Object> guest = new LinkedHashMap<>();
        guest.put("fullName", "Khach Gia");
        guest.put("idNumber", idNumber);
        guest.put("password", "Correct-Horse-9");
        return guest;
    }

    /** Gọi nội bộ (self-invocation): không qua proxy nên không có aspect. Chỉ để ghi nhận hành vi. */
    @Transactional
    public void callAuditedInternally(long hotelId, String name) {
        renameHotel(hotelId, name, null);
    }
}
